package com.espalearn.recorridos.integration.groq;

import com.espalearn.recorridos.integration.groq.ClienteGroq.*;
import com.espalearn.recorridos.service.SelectorContextoFeedback.Contexto;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

/** Prueba el intercambio HTTP real contra un servidor falso en loopback. */
class ClienteGroqTest {
    private static final String RUTA = "/openai/v1/chat/completions";
    private static final String DATO = "La pera es más angosta arriba y la manzana es más redonda.";
    private static final String TEXTO = "¡Observa la pera, más angosta arriba, y la manzana, más redonda!";
    private static final Contexto CONFUSION = new Contexto("Pera", "Manzana", DATO);
    private static final Map<String, Object> USO = Map.of("prompt_tokens", 166, "completion_tokens", 88,
            "total_tokens", 254, "completion_tokens_details", Map.of("reasoning_tokens", 55));
    private static final Uso MEDICION = new Uso(166, 88, 254, 55);

    private final ObjectMapper json = new ObjectMapper();
    private final AtomicInteger peticiones = new AtomicInteger();
    private final AtomicReference<Solicitud> recibida = new AtomicReference<>();
    private HttpServer servidor;
    private HttpClient http;

    private record Solicitud(String metodo, String autorizacion, String mediaType, String cuerpo) { }

    @BeforeEach void preparar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.start();
        http = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY)
                .followRedirects(HttpClient.Redirect.NEVER).connectTimeout(Duration.ofSeconds(3)).build();
    }

    @AfterEach void cerrar() {
        if (servidor != null) { servidor.stop(0); }
        if (http != null) { http.close(); }
    }

    @Test void enviaSoloContextoEditorialYConservaAcentosYUso() {
        responder(200, "application/json; charset=utf-8", utf8(respuesta(TEXTO, "stop", USO)), null);
        assertEquals(new Frase(TEXTO, Optional.of(MEDICION)), cliente(3).generar(CONFUSION));
        assertEquals(1, peticiones.get());

        Solicitud enviada = recibida.get();
        assertEquals("POST", enviada.metodo());
        assertEquals("Bearer clave-ficticia", enviada.autorizacion());
        assertEquals("application/json", enviada.mediaType());
        var contenido = json.readTree(enviada.cuerpo());
        assertEquals("openai/gpt-oss-20b", contenido.path("model").stringValue());
        assertEquals("low", contenido.path("reasoning_effort").stringValue());
        assertEquals(256, contenido.path("max_completion_tokens").intValue());
        var streaming = contenido.path("stream");
        var razonamiento = contenido.path("include_reasoning");
        assertTrue(streaming.isBoolean() && !streaming.booleanValue());
        assertTrue(razonamiento.isBoolean() && !razonamiento.booleanValue());
        assertTrue(contenido.path("reasoning_format").isMissingNode());
        var mensajes = contenido.path("messages");
        assertEquals(2, mensajes.size());
        assertEquals("system", mensajes.path(0).path("role").stringValue());
        assertEquals("user", mensajes.path(1).path("role").stringValue());
        var datos = json.readTree(mensajes.path(1).path("content").stringValue());
        assertEquals(Set.of("palabraObjetivo", "opcionElegida", "datoEditorial"), datos.propertyNames());
        assertEquals("Pera", datos.path("palabraObjetivo").stringValue());
        assertEquals("Manzana", datos.path("opcionElegida").stringValue());
        assertEquals(DATO, datos.path("datoEditorial").stringValue());
    }

    @Test void refuerzoNoEnviaOpcionYUsoAusenteNoEquivaleACero() {
        String frase = "¡Recuerda que el pan se prepara con harina!";
        responder(200, "application/json", utf8(respuesta(frase, "stop", null)), null);
        var contexto = new Contexto("Pan", null, "El pan se prepara con harina.");
        assertEquals(new Frase(frase, Optional.empty()), cliente(3).generar(contexto));
        var pedido = json.readTree(recibida.get().cuerpo());
        var datos = json.readTree(pedido.path("messages").path(1).path("content").stringValue());
        assertTrue(datos.path("opcionElegida").isMissingNode());
    }

    @Test void truncadaConservaUsoPeroNoEntregaFrase() {
        responder(200, "application/json", utf8(respuesta(TEXTO, "length", USO)), null);
        var fallo = fallo(cliente(3).generar(CONFUSION), Motivo.RESPUESTA_INVALIDA);
        assertEquals(Optional.of(MEDICION), fallo.uso());
        assertEquals(1, peticiones.get());
    }

    @ParameterizedTest
    @ValueSource(strings = {"¡Muy bien, sigue practicando!", "Mira la pera.", "   ", "Pera\nManzana",
            "Mira la pera y el manzanal."})
    void rechazaFraseInutilParaLaConfusion(String texto) {
        responder(200, "application/json", utf8(respuesta(texto, "stop", USO)), null);
        fallo(cliente(3).generar(CONFUSION), Motivo.RESPUESTA_INVALIDA);
    }

    @Test void rechazaJsonIncompleto() {
        responder(200, "application/json", utf8("{\"choices\":["), null);
        fallo(cliente(3).generar(CONFUSION), Motivo.RESPUESTA_INVALIDA);
    }

    @Test void rechazaJsonConContenidoPosterior() {
        responder(200, "application/json", utf8(respuesta(TEXTO, "stop", USO) + " {}"), null);
        fallo(cliente(3).generar(CONFUSION), Motivo.RESPUESTA_INVALIDA);
    }

    @Test void rechazaUtf8Invalido() {
        responder(200, "application/json", respuesta(TEXTO, "stop", USO).getBytes(StandardCharsets.ISO_8859_1), null);
        fallo(cliente(3).generar(CONFUSION), Motivo.RESPUESTA_INVALIDA);
    }

    @Test void rechazaOtroFormatoAunqueContengaJson() {
        responder(200, "text/plain", utf8(respuesta(TEXTO, "stop", USO)), null);
        fallo(cliente(3).generar(CONFUSION), Motivo.RESPUESTA_INVALIDA);
    }

    @Test void cuotaConRetryAfterNoReintenta() {
        responder(429, "text/plain", utf8("rate limited"), "12");
        var fallo = fallo(cliente(3).generar(CONFUSION), Motivo.CUOTA);
        assertEquals(429, fallo.estadoHttp());
        assertEquals(Optional.of("12"), fallo.retryAfter());
        assertEquals(1, peticiones.get());
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 403, 503})
    void clasificaErroresSinExponerElCuerpoNiReintentar(int estado) {
        responder(estado, "text/html", utf8("<html>error remoto</html>"), null);
        var motivo = estado == 503 ? Motivo.HTTP : Motivo.CREDENCIALES;
        assertEquals(new Fallo(motivo, estado, Optional.empty(), Optional.empty()), cliente(3).generar(CONFUSION));
        assertEquals(1, peticiones.get());
    }

    @Test void timeoutAunqueLasCabecerasLleguenSiFaltaElCuerpo() {
        var liberarCuerpo = new CountDownLatch(1);
        var cabecerasEnviadas = new CountDownLatch(1);
        registrar(intercambio -> {
            intercambio.getResponseHeaders().set("Content-Type", "application/json");
            intercambio.sendResponseHeaders(200, 1000);
            intercambio.getResponseBody().write('{');
            intercambio.getResponseBody().flush();
            cabecerasEnviadas.countDown();
            try { liberarCuerpo.await(6, TimeUnit.SECONDS); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        try {
            var resultado = cliente(2).generar(CONFUSION);
            assertEquals(0, cabecerasEnviadas.getCount());
            fallo(resultado, Motivo.TIMEOUT);
            assertEquals(1, peticiones.get());
        } finally {
            liberarCuerpo.countDown();
        }
    }

    @Test void contextoInvalidoNoHaceLaPeticion() {
        responder(200, "application/json", utf8(respuesta(TEXTO, "stop", USO)), null);
        fallo(cliente(3).generar(new Contexto("Pera", "Manzana", " ")), Motivo.CONTEXTO_INVALIDO);
        assertEquals(0, peticiones.get());
    }

    private ClienteGroq cliente(int timeoutSegundos) {
        URI endpoint = URI.create("http://127.0.0.1:" + servidor.getAddress().getPort() + RUTA);
        return new ClienteGroq(json, "clave-ficticia",
                new Configuracion("openai/gpt-oss-20b", 256, Duration.ofSeconds(timeoutSegundos)), endpoint, http);
    }

    private static Fallo fallo(Resultado resultado, Motivo motivo) {
        var fallo = assertInstanceOf(Fallo.class, resultado);
        assertEquals(motivo, fallo.motivo());
        return fallo;
    }

    private String respuesta(String texto, String fin, Map<String, Object> uso) {
        var raiz = json.createObjectNode();
        var opcion = raiz.putArray("choices").addObject();
        opcion.put("finish_reason", fin).putObject("message").put("content", texto);
        if (uso != null) { raiz.set("usage", json.valueToTree(uso)); }
        return json.writeValueAsString(raiz);
    }

    private void responder(int codigo, String tipo, byte[] cuerpo, String retryAfter) {
        registrar(intercambio -> {
            intercambio.getResponseHeaders().set("Content-Type", tipo);
            if (retryAfter != null) { intercambio.getResponseHeaders().set("Retry-After", retryAfter); }
            intercambio.sendResponseHeaders(codigo, cuerpo.length);
            intercambio.getResponseBody().write(cuerpo);
        });
    }

    private void registrar(HttpHandler handler) {
        servidor.createContext(RUTA, intercambio -> {
            try (intercambio) {
                peticiones.incrementAndGet();
                recibida.set(new Solicitud(intercambio.getRequestMethod(), intercambio.getRequestHeaders().getFirst("Authorization"),
                        intercambio.getRequestHeaders().getFirst("Content-Type"),
                        new String(intercambio.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
                handler.handle(intercambio);
            }
        });
    }

    private static byte[] utf8(String texto) { return texto.getBytes(StandardCharsets.UTF_8); }
}
