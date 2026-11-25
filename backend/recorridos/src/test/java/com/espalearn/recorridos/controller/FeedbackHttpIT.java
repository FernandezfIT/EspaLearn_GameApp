package com.espalearn.recorridos.controller;

import com.espalearn.recorridos.RecorridosApplication;
import com.espalearn.recorridos.dto.CierreEtapaRequest;
import com.espalearn.recorridos.service.GeneradorFeedback;
import com.espalearn.recorridos.service.SelectorContextoFeedback.Contexto;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.*;
import static org.junit.jupiter.api.Assertions.*;

/** HTTP y MySQL reales con un generador controlado que nunca consume cuota. */
@SpringBootTest(classes = {RecorridosApplication.class, FeedbackHttpIT.ProveedorPrueba.class},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "espalearn.groq.enabled=false")
@ActiveProfiles("demo")
class FeedbackHttpIT {
    @DynamicPropertySource static void base(DynamicPropertyRegistry p) {
        String url = System.getenv().getOrDefault("F1_TEST_DB_URL", "jdbc:mysql://127.0.0.1:3308/espalearn_test?connectionTimeZone=UTC");
        if (!url.contains("/espalearn_test?")) throw new IllegalStateException("La integración exige espalearn_test.");
        p.add("spring.datasource.url", () -> url);
        p.add("spring.datasource.password", () -> Objects.requireNonNull(System.getenv("MYSQL_PASSWORD")));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ProveedorPrueba {
        @Bean GeneradorSimulado generadorFeedback() { return new GeneradorSimulado(); }
    }

    static class GeneradorSimulado implements GeneradorFeedback {
        final AtomicInteger llamadas = new AtomicInteger();
        volatile Function<Contexto, Optional<Borrador>> respuesta = GeneradorSimulado::frase;
        @Override public Optional<Borrador> generar(Contexto contexto) {
            assertFalse(TransactionSynchronizationManager.isActualTransactionActive(), "El proveedor no puede quedar en una transacción");
            llamadas.incrementAndGet();
            return respuesta.apply(contexto);
        }
        private static Optional<Borrador> frase(Contexto contexto) {
            return Optional.of(new Borrador("¡Repasa esta palabra: " + contexto.palabra() + "!", "modelo-simulado"));
        }
    }

    @LocalServerPort int puerto;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate sql;
    @Autowired GeneradorSimulado proveedor;
    private HttpClient http;

    private record Respuesta(int status, JsonNode cuerpo) { }
    private record RecorridoPrueba(UUID aprendiz, String id, List<String> palabras) {
        String ruta() { return "/api/v1/aprendices/" + aprendiz + "/recorridos/" + id; }
        String feedback() { return ruta() + "/etapas/descubrir/feedback"; }
    }

    @BeforeEach void preparar() {
        http = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY).build();
        proveedor.llamadas.set(0);
        proveedor.respuesta = GeneradorSimulado::frase;
    }

    @AfterEach void cerrarHttp() { http.close(); }

    @Test void exigeCierreYPropietarioYGetNuncaReserva() throws Exception {
        var recorrido = crear();
        for (String metodo : List.of("GET", "POST")) {
            var sinCierre = pedir(metodo, recorrido.feedback(), null);
            assertEquals(409, sinCierre.status());
            assertEquals("ETAPA_NO_CONFIRMADA", sinCierre.cuerpo().path("codigo").asText());
        }
        confirmar(recorrido, "descubrir");
        for (String metodo : List.of("GET", "POST")) {
            assertEquals(404, pedir(metodo, recorrido.feedback().replace(recorrido.aprendiz().toString(),
                    UUID.randomUUID().toString()), null).status());
        }
        assertFeedback("SIN_GENERAR", "LOCAL", pedir("GET", recorrido.feedback(), null));
        assertEquals(0, proveedor.llamadas.get());
        assertEquals(0L, filas(recorrido));
    }

    @Test void reutilizaLaFrasePorPostYGet() throws Exception {
        var recorrido = crear();
        confirmar(recorrido, "descubrir");
        var generado = assertFeedback("DISPONIBLE", "GROQ", pedir("POST", recorrido.feedback(), null));
        assertTrue(generado.path("texto").asText().startsWith("¡Repasa"));
        assertEquals(generado, pedir("GET", recorrido.feedback(), null).cuerpo());
        assertEquals(generado, pedir("POST", recorrido.feedback(), null).cuerpo());
        assertEquals(1, proveedor.llamadas.get());
        assertEquals(1L, filas(recorrido));
    }

    @Test void proveedorQueFallaConservaAlternativaYAvance() throws Exception {
        proveedor.respuesta = contexto -> { throw new IllegalStateException("Detalle privado simulado"); };
        var recorrido = crear();
        confirmar(recorrido, "descubrir");
        var local = assertFeedback("DISPONIBLE", "LOCAL", pedir("POST", recorrido.feedback(), null));
        assertFalse(local.path("texto").asText().contains("privado"));
        assertEquals(local, pedir("POST", recorrido.feedback(), null).cuerpo());
        assertEquals(local, pedir("GET", recorrido.feedback(), null).cuerpo());
        confirmar(recorrido, "con_apoyo");
        assertEquals(1, proveedor.llamadas.get());
        assertEquals(1L, filas(recorrido));
    }

    @Test void duplicadoVeReservaYNoBloqueaElCierreSiguiente() throws Exception {
        var recorrido = crear();
        confirmar(recorrido, "descubrir");
        var entro = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        retenerProveedor(entro, liberar);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var primero = pool.submit(() -> pedir("POST", recorrido.feedback(), null));
            try {
                assertTrue(entro.await(5, TimeUnit.SECONDS));
                var esperando = assertFeedback("GENERANDO", "LOCAL", pedir("GET", recorrido.feedback(), null));
                assertEquals(esperando, pedir("POST", recorrido.feedback(), null).cuerpo());
                confirmar(recorrido, "con_apoyo");
                assertEquals(1, proveedor.llamadas.get());
                assertEquals(1L, filas(recorrido));
            } finally { liberar.countDown(); }
            assertFeedback("DISPONIBLE", "GROQ", primero.get(5, TimeUnit.SECONDS));
        }
    }

    @Test void reservaVencidaNoReintentaNiPublicaLaRespuestaTardia() throws Exception {
        var recorrido = crear();
        confirmar(recorrido, "descubrir");
        var entro = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        retenerProveedor(entro, liberar);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var primero = pool.submit(() -> pedir("POST", recorrido.feedback(), null));
            try {
                assertTrue(entro.await(5, TimeUnit.SECONDS));
                assertEquals(1, sql.update("""
                        UPDATE feedback_etapa SET vence_ms=0 WHERE cierre_id IN
                        (SELECT id FROM cierres_etapa WHERE recorrido_id=?)
                        """, recorrido.id()));
                assertFeedback("DISPONIBLE", "LOCAL", pedir("GET", recorrido.feedback(), null));
                assertFeedback("DISPONIBLE", "LOCAL", pedir("POST", recorrido.feedback(), null));
            } finally { liberar.countDown(); }
            assertFeedback("DISPONIBLE", "LOCAL", primero.get(5, TimeUnit.SECONDS));
            assertEquals(1L, filas(recorrido));
            assertEquals(1, proveedor.llamadas.get());
        }
    }

    @Test void descartaDependenciasYLiberaPalabrasSinReejecutarIniciosAnteriores() throws Exception {
        UUID aprendiz = UUID.randomUUID(), solicitud = UUID.randomUUID(), alias = UUID.randomUUID();
        var recorrido = crear(aprendiz, solicitud);
        assertEquals(200, iniciar(aprendiz, alias).status());
        confirmar(recorrido, "descubrir");
        assertFeedback("DISPONIBLE", "GROQ", pedir("POST", recorrido.feedback(), null));
        String cierre = sql.queryForObject("SELECT id FROM cierres_etapa WHERE recorrido_id=?", String.class, recorrido.id());

        assertEquals(204, pedir("DELETE", recorrido.ruta(), null).status());
        assertEquals(404, pedir("DELETE", recorrido.ruta(), null).status());
        assertEquals(404, pedir("GET", recorrido.ruta(), null).status());
        assertEquals(404, pedir("GET", recorrido.feedback(), null).status());
        assertEquals(1L, sql.queryForObject("SELECT COUNT(*) FROM aprendices WHERE id=?", Long.class, aprendiz.toString()));
        for (String tabla : List.of("cierres_etapa", "recorrido_etapas", "recorrido_palabras")) {
            assertEquals(0L, sql.queryForObject("SELECT COUNT(*) FROM " + tabla + " WHERE recorrido_id=?", Long.class, recorrido.id()));
        }
        assertEquals(0L, sql.queryForObject("SELECT COUNT(*) FROM feedback_etapa WHERE cierre_id=?", Long.class, cierre));
        for (UUID previa : List.of(solicitud, alias)) {
            var reintento = iniciar(aprendiz, previa);
            assertEquals(409, reintento.status());
            assertEquals("SOLICITUD_DESCARTADA", reintento.cuerpo().path("codigo").asText());
        }
        assertEquals(204, pedir("GET", "/api/v1/aprendices/" + aprendiz + "/recorridos/activo", null).status());
        var nuevo = crear(aprendiz, UUID.randomUUID());
        assertNotEquals(recorrido.id(), nuevo.id());
        assertEquals(new HashSet<>(recorrido.palabras()), new HashSet<>(nuevo.palabras()));
    }

    @Test void noDescartaUnRecorridoAjenoNiUnCompletado() throws Exception {
        var recorrido = crear();
        var ajeno = crear();
        confirmar(recorrido, "descubrir");
        assertEquals(404, pedir("DELETE", recorrido.ruta().replace(recorrido.aprendiz().toString(),
                ajeno.aprendiz().toString()), null).status());
        confirmar(recorrido, "con_apoyo");
        confirmar(recorrido, "menos_apoyo");
        var rechazo = pedir("DELETE", recorrido.ruta(), null);
        assertEquals(409, rechazo.status());
        assertEquals("RECORRIDO_COMPLETADO", rechazo.cuerpo().path("codigo").asText());
        var conservado = pedir("GET", recorrido.ruta(), null);
        assertEquals(200, conservado.status());
        assertEquals("COMPLETADO", conservado.cuerpo().path("estado").asText());
        assertEquals(3, conservado.cuerpo().path("etapasConfirmadas").size());
    }

    @Test void descartarDuranteGeneracionRechazaLaFraseTardiaSinResucitarFilas() throws Exception {
        var recorrido = crear();
        confirmar(recorrido, "descubrir");
        var entro = new CountDownLatch(1);
        var liberar = new CountDownLatch(1);
        retenerProveedor(entro, liberar);
        try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
            var primero = pool.submit(() -> pedir("POST", recorrido.feedback(), null));
            try {
                assertTrue(entro.await(5, TimeUnit.SECONDS));
                assertEquals(1L, filas(recorrido));
                assertEquals(204, pedir("DELETE", recorrido.ruta(), null).status());
            } finally { liberar.countDown(); }
            assertEquals(404, primero.get(5, TimeUnit.SECONDS).status());
            assertEquals(0L, filas(recorrido));
            assertEquals(404, pedir("POST", recorrido.feedback(), null).status());
            assertEquals(1, proveedor.llamadas.get());
        }
    }

    private void retenerProveedor(CountDownLatch entro, CountDownLatch liberar) {
        proveedor.respuesta = contexto -> {
            entro.countDown();
            try {
                if (!liberar.await(15, TimeUnit.SECONDS)) { return Optional.empty(); }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return Optional.empty();
            }
            return GeneradorSimulado.frase(contexto);
        };
    }

    private RecorridoPrueba crear() throws Exception { return crear(UUID.randomUUID(), UUID.randomUUID()); }

    private Respuesta iniciar(UUID aprendiz, UUID solicitud) throws Exception {
        return pedir("POST", "/api/v1/aprendices/" + aprendiz + "/recorridos", Map.of("solicitudId",
                solicitud, "tipo", "NORMAL", "versionCatalogo", "prueba-3-v1"));
    }

    private RecorridoPrueba crear(UUID aprendiz, UUID solicitud) throws Exception {
        var respuesta = iniciar(aprendiz, solicitud);
        assertEquals(201, respuesta.status());
        var cuerpo = respuesta.cuerpo();
        List<String> palabras = new ArrayList<>();
        cuerpo.path("palabraIds").forEach(n -> palabras.add(n.asText()));
        return new RecorridoPrueba(aprendiz, cuerpo.path("recorridoId").asText(), palabras);
    }

    private void confirmar(RecorridoPrueba r, String etapa) throws Exception {
        var resultados = r.palabras().stream().map(id -> new CierreEtapaRequest.Resultado(id,
                "descubrir".equals(etapa) ? null : id + "_a", false)).toList();
        var respuesta = pedir("PUT", r.ruta() + "/etapas/" + etapa,
                new CierreEtapaRequest(UUID.randomUUID(), "prueba-3-v1", etapa, resultados));
        assertEquals(200, respuesta.status());
        assertTrue(respuesta.cuerpo().path("etapasConfirmadas").valueStream().anyMatch(x -> etapa.equals(x.asText())));
    }

    private long filas(RecorridoPrueba r) {
        return sql.queryForObject("""
                SELECT COUNT(*) FROM feedback_etapa f JOIN cierres_etapa c ON f.cierre_id=c.id WHERE c.recorrido_id=?
                """, Long.class, r.id());
    }

    private Respuesta pedir(String metodo, String ruta, Object cuerpo) throws Exception {
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + puerto + ruta)).timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json").method(metodo, cuerpo == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(cuerpo))).build();
        var respuesta = http.send(req, HttpResponse.BodyHandlers.ofString());
        return new Respuesta(respuesta.statusCode(), json.readTree(respuesta.body()));
    }

    private static JsonNode assertFeedback(String estado, String origen, Respuesta respuesta) {
        assertEquals(200, respuesta.status());
        assertEquals(estado, respuesta.cuerpo().path("estado").asText());
        assertEquals(origen, respuesta.cuerpo().path("origen").asText());
        assertFalse(respuesta.cuerpo().path("texto").asText().isBlank());
        return respuesta.cuerpo();
    }
}
