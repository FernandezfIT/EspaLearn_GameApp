package com.espalearn.recorridos.integration.groq;

import com.espalearn.recorridos.service.SelectorContextoFeedback.Contexto;
import java.net.URI;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Pattern;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.*;

/** Adaptador de Groq. No guarda avance, no decide si debe llamar y no reintenta errores. */
public final class ClienteGroq {
    private static final URI ENDPOINT = URI.create("https://api.groq.com/openai/v1/chat/completions");
    private static final int MAX_CARACTERES_FRASE = 200;
    private static final String INSTRUCCION = """
            Habla al jugador: escribe una sola frase breve y amable en español sencillo.
            Menciona la palabra objetivo y la opción elegida, si viene incluida.
            Usa sólo el dato editorial. No inventes hechos, diferencias ni resultados.
            """;

    private final HttpClient http;
    private final ObjectMapper json;
    private final URI endpoint;
    private final String clave;
    private final Configuracion config;

    public record Configuracion(String modelo, int maxTokensGenerados, Duration timeout) {
        public Configuracion {
            if (modelo == null || modelo.isBlank() || maxTokensGenerados <= 0 || timeout == null
                    || timeout.isZero() || timeout.isNegative() || timeout.compareTo(Duration.ofMinutes(1)) > 0) {
                throw new IllegalArgumentException("Configuración Groq inválida");
            }
        }
    }

    public sealed interface Resultado permits Frase, Fallo { }
    public record Uso(int entrada, int generacion, int total, Integer razonamiento) { }
    public record Frase(String texto, Optional<Uso> uso) implements Resultado { }
    public record Fallo(Motivo motivo, Integer estadoHttp, Optional<String> retryAfter, Optional<Uso> uso)
            implements Resultado { }
    public enum Motivo {
        CONTEXTO_INVALIDO, TIMEOUT, INTERRUMPIDO, TRANSPORTE, CUOTA, CREDENCIALES, HTTP, RESPUESTA_INVALIDA
    }

    public ClienteGroq(ObjectMapper json, String clave, Configuracion config) {
        this(json, clave, config, ENDPOINT, HttpClient.newBuilder()
                .connectTimeout(config.timeout()).followRedirects(HttpClient.Redirect.NEVER).build());
    }

    // Permite probar con credencial ficticia y un servidor local, sin cambiar el destino de producción.
    ClienteGroq(ObjectMapper json, String clave, Configuracion config, URI endpoint, HttpClient http) {
        if (clave == null || clave.isBlank() || clave.chars().anyMatch(c -> c <= 32 || c >= 127)) {
            throw new IllegalArgumentException("Clave Groq inválida");
        }
        this.json = Objects.requireNonNull(json);
        this.clave = clave;
        this.config = Objects.requireNonNull(config);
        this.endpoint = Objects.requireNonNull(endpoint);
        this.http = Objects.requireNonNull(http);
    }

    public Resultado generar(Contexto contexto) {
        if (contexto == null || !tieneTexto(contexto.palabra()) || !tieneTexto(contexto.datoEditorial())
                || (contexto.opcionElegida() != null && !tieneTexto(contexto.opcionElegida()))) {
            return fallo(Motivo.CONTEXTO_INVALIDO);
        }
        var peticion = HttpRequest.newBuilder(endpoint)
                .header("Authorization", "Bearer " + clave)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .timeout(config.timeout())
                .POST(HttpRequest.BodyPublishers.ofString(cuerpo(contexto), StandardCharsets.UTF_8))
                .build();

        var pendiente = http.sendAsync(peticion, HttpResponse.BodyHandlers.ofByteArray());
        try {
            // En Java 21 acotamos también la espera del cuerpo, no sólo la de las cabeceras.
            return interpretar(pendiente.get(config.timeout().toNanos(), TimeUnit.NANOSECONDS), contexto);
        } catch (TimeoutException e) {
            pendiente.cancel(true);
            return fallo(Motivo.TIMEOUT);
        } catch (InterruptedException e) {
            pendiente.cancel(true);
            Thread.currentThread().interrupt();
            return fallo(Motivo.INTERRUMPIDO);
        } catch (ExecutionException e) {
            return fallo(e.getCause() instanceof HttpTimeoutException ? Motivo.TIMEOUT : Motivo.TRANSPORTE);
        }
    }

    private String cuerpo(Contexto contexto) {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("palabraObjetivo", contexto.palabra());
        if (contexto.opcionElegida() != null) { datos.put("opcionElegida", contexto.opcionElegida()); }
        datos.put("datoEditorial", contexto.datoEditorial());
        return json.writeValueAsString(Map.of(
                "model", config.modelo(), "reasoning_effort", "low", "include_reasoning", false,
                "max_completion_tokens", config.maxTokensGenerados(), "stream", false,
                "messages", List.of(Map.of("role", "system", "content", INSTRUCCION),
                        Map.of("role", "user", "content", json.writeValueAsString(datos)))));
    }

    private Resultado interpretar(HttpResponse<byte[]> respuesta, Contexto contexto) {
        int estado = respuesta.statusCode();
        if (estado != 200) {
            Motivo motivo = switch (estado) {
                case 429 -> Motivo.CUOTA;
                case 401, 403 -> Motivo.CREDENCIALES;
                default -> Motivo.HTTP;
            };
            var retryAfter = motivo == Motivo.CUOTA ? respuesta.headers().firstValue("Retry-After")
                    : Optional.<String>empty();
            return new Fallo(motivo, estado, retryAfter, Optional.empty());
        }
        var tipo = respuesta.headers().firstValue("Content-Type").orElse("").split(";", 2)[0].strip();
        if (!"application/json".equalsIgnoreCase(tipo)) { return respuestaInvalida(Optional.empty()); }

        try {
            String cuerpo = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(respuesta.body())).toString();
            JsonNode raiz = json.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(cuerpo);
            if (raiz == null || !raiz.isObject()) { return respuestaInvalida(Optional.empty()); }
            Optional<Uso> uso = leerUso(raiz.path("usage"));
            JsonNode opciones = raiz.path("choices");
            if (!opciones.isArray() || opciones.size() != 1) { return respuestaInvalida(uso); }
            JsonNode opcion = opciones.path(0);
            String texto = opcion.path("message").path("content").stringValue();
            if (!"stop".equals(opcion.path("finish_reason").stringValue()) || !fraseValida(texto, contexto)) {
                return respuestaInvalida(uso);
            }
            return new Frase(texto.strip(), uso);
        } catch (CharacterCodingException | JacksonException e) {
            return respuestaInvalida(Optional.empty());
        }
    }

    private static Optional<Uso> leerUso(JsonNode nodo) {
        Integer entrada = entero(nodo.path("prompt_tokens"));
        Integer generacion = entero(nodo.path("completion_tokens"));
        Integer total = entero(nodo.path("total_tokens"));
        Integer razonamiento = entero(nodo.path("completion_tokens_details").path("reasoning_tokens"));
        if (entrada == null || generacion == null || total == null || total != (long) entrada + generacion) {
            return Optional.empty();
        }
        return Optional.of(new Uso(entrada, generacion, total,
                razonamiento != null && razonamiento <= generacion ? razonamiento : null));
    }

    private static Integer entero(JsonNode nodo) {
        return nodo.isIntegralNumber() && nodo.canConvertToInt() && nodo.intValue() >= 0 ? nodo.intValue() : null;
    }

    private static boolean fraseValida(String texto, Contexto contexto) {
        return tieneTexto(texto) && texto.codePointCount(0, texto.length()) <= MAX_CARACTERES_FRASE
                && texto.codePoints().noneMatch(c -> Character.isISOControl(c) || c == 0x2028 || c == 0x2029
                        || c == 0xFFFD)
                && menciona(texto, contexto.palabra())
                && (contexto.opcionElegida() == null || menciona(texto, contexto.opcionElegida()));
    }

    private static boolean menciona(String frase, String palabra) {
        String limite = "[\\p{L}\\p{M}\\p{N}]";
        return Pattern.compile("(?<!" + limite + ")" + Pattern.quote(normalizar(palabra.strip())) + "(?!" + limite + ")")
                .matcher(normalizar(frase)).find();
    }

    private static String normalizar(String texto) {
        return Normalizer.normalize(texto.toLowerCase(Locale.ROOT), Normalizer.Form.NFC);
    }

    private static boolean tieneTexto(String texto) { return texto != null && !texto.isBlank(); }

    private static Fallo fallo(Motivo motivo) {
        return new Fallo(motivo, null, Optional.empty(), Optional.empty());
    }

    private static Fallo respuestaInvalida(Optional<Uso> uso) {
        return new Fallo(Motivo.RESPUESTA_INVALIDA, 200, Optional.empty(), uso);
    }
}
