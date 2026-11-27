package com.espalearn.recorridos.controller;

import com.espalearn.recorridos.RecorridosApplication;
import com.espalearn.recorridos.dto.CierreEtapaRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import tools.jackson.databind.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

/** Contrato HTTP y proyección sobre MySQL aislado. Los catálogos ampliados son fixtures sintéticos. */
@SpringBootTest(classes = RecorridosApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "espalearn.groq.enabled=false")
@ActiveProfiles("demo")
class MapaHttpIT {
    @DynamicPropertySource static void base(DynamicPropertyRegistry p) {
        String url = System.getenv().getOrDefault("F1_TEST_DB_URL", "jdbc:mysql://127.0.0.1:3308/espalearn_test?connectionTimeZone=UTC");
        if (!url.contains("/espalearn_test?")) throw new IllegalStateException("El mapa exige MySQL de pruebas.");
        p.add("spring.datasource.url", () -> url);
        p.add("spring.datasource.password", () -> Objects.requireNonNull(System.getenv("MYSQL_PASSWORD")));
    }
    @LocalServerPort int puerto;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate sql;
    final HttpClient http = HttpClient.newHttpClient();
    final Map<String, Map<String, JsonNode>> cartas = new HashMap<>();
    private record Respuesta(int status, JsonNode cuerpo, String cache) { }
    private String ruta(UUID a) { return "/api/v1/aprendices/" + a; }
    private Respuesta pedir(String metodo, String path, Object body) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + puerto + path)).timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json").method(metodo, body == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        return new Respuesta(response.statusCode(), response.body().isEmpty() ? null : json.readTree(response.body()),
                response.headers().firstValue("Cache-Control").orElse(""));
    }
    private JsonNode mapa(UUID a, String version) throws Exception {
        var r = pedir("GET", ruta(a) + "/mapa?version=" + version, null);
        assertEquals(200, r.status(), () -> String.valueOf(r.cuerpo())); assertEquals("no-store", r.cache());
        return r.cuerpo();
    }
    private JsonNode crear(UUID a, String version, String tipo) throws Exception {
        var r = pedir("POST", ruta(a) + "/recorridos", Map.of("solicitudId", UUID.randomUUID(), "tipo", tipo, "versionCatalogo", version));
        assertEquals(201, r.status(), () -> String.valueOf(r.cuerpo())); return r.cuerpo();
    }
    private void cerrar(UUID a, JsonNode r, String etapa) throws Exception {
        String version = r.path("versionCatalogo").asText();
        if (!cartas.containsKey(version)) {
            var catalogo = pedir("GET", "/api/v1/catalogo?version=" + version, null);
            assertEquals(200, catalogo.status()); var porId = new HashMap<String, JsonNode>();
            catalogo.cuerpo().path("palabras").forEach(p -> porId.put(p.path("palabraId").asText(), p)); cartas.put(version, porId);
        }
        var resultados = new ArrayList<CierreEtapaRequest.Resultado>();
        for (JsonNode id : r.path("palabraIds")) {
            String opcion = etapa.equals("descubrir") ? null : cartas.get(version).get(id.asText()).path("opciones").get(0).path("id").asText();
            resultados.add(new CierreEtapaRequest.Resultado(id.asText(), opcion, etapa.equals("menos_apoyo")));
        }
        var c = new CierreEtapaRequest(UUID.randomUUID(), version, etapa, resultados);
        assertEquals(200, pedir("PUT", ruta(a) + "/recorridos/" + r.path("recorridoId").asText() + "/etapas/" + etapa, c).status());
    }
    private void completar(UUID a, JsonNode r) throws Exception {
        for (String etapa : List.of("descubrir", "con_apoyo", "menos_apoyo")) cerrar(a, r, etapa);
    }
    private JsonNode asignado(JsonNode m, int numero) { return m.path("bloques").get(numero - 1).path("asignacion").path("recorrido"); }
    private String fixture(int cantidad, List<String> reutilizadas) {
        String version = "mapa-" + UUID.randomUUID().toString().replace("-", "");
        // Datos de prueba declarados, no vocabulario editorial ni imágenes validadas para 150 palabras.
        for (int i = 0; i < cantidad; i++) {
            String id = i < reutilizadas.size() ? reutilizadas.get(i) : "s" + String.format(Locale.ROOT, "%03d", i);
            sql.update("""
                    INSERT INTO palabras(palabra_id, version_catalogo, texto_espanol, apoyo_turco, explicacion,
                    imagen_clave, opcion_uno_id, opcion_uno_texto, opcion_dos_id, opcion_dos_texto, respuesta_esperada_id)
                    VALUES (?, ?, ?, 'Apoyo sintético', 'Explicación sintética', 'ilustracion_pan', ?, 'Opción sintética A', ?, 'Opción sintética B', ?)
                    """, id, version, "Ficha sintética " + id, id + "_a", id + "_b", id + "_a");
        }
        return version;
    }

    @Test void catalogoProvisionalRealConservaContenidoOriginalYUnicode() throws Exception {
        var antiguo = pedir("GET", "/api/v1/catalogo?version=prueba-3-v1", null);
        assertEquals(3, antiguo.cuerpo().path("palabras").size());
        var nuevo = pedir("GET", "/api/v1/catalogo?version=provisional-60-v1", null);
        assertEquals(200, nuevo.status()); assertEquals(60, nuevo.cuerpo().path("palabras").size());
        var ids = new HashSet<String>(); var porId = new HashMap<String, JsonNode>();
        nuevo.cuerpo().path("palabras").forEach(p -> {
            assertTrue(ids.add(p.path("palabraId").asText())); porId.put(p.path("palabraId").asText(), p);
            assertTrue(p.path("imagenClave").asText().startsWith("openmoji_"));
            var opciones = new HashSet<String>();
            p.path("opciones").forEach(o -> opciones.add(o.path("id").asText()));
            assertTrue(opciones.contains(p.path("respuestaEsperadaId").asText()));
        });
        assertEquals("İnek", porId.get("vaca").path("apoyoTurco").asText());
        assertEquals("Mıknatıs", porId.get("iman").path("apoyoTurco").asText());
        assertEquals("Kurşun kalem", porId.get("lapiz").path("apoyoTurco").asText());
        assertEquals(antiguo.cuerpo(), pedir("GET", "/api/v1/catalogo?version=prueba-3-v1", null).cuerpo());
    }
    @Test void catalogoRealAmpliaDeTresASesentaSinRepetirNiReescribirHistoria() throws Exception {
        UUID a = UUID.randomUUID(); String v = "provisional-60-v1";
        var original = crear(a, "prueba-3-v1", "NORMAL"); completar(a, original);
        String id = original.path("recorridoId").asText();
        var guardado = pedir("GET", ruta(a) + "/recorridos/" + id, null).cuerpo();
        var repasoAnterior = crear(a, "prueba-3-v1", "REPASO"); completar(a, repasoAnterior);
        var m = mapa(a, v); assertEquals(20, m.path("bloques").size());
        assertEquals(3, m.path("completadasUnicas").asInt()); assertFalse(m.path("repasoDisponible").asBoolean());
        assertEquals(guardado, asignado(m, 1));
        for (int i = 1; i < 20; i++) assertTrue(m.path("bloques").get(i).path("asignacion").isNull());
        assertEquals(409, pedir("POST", ruta(a) + "/recorridos", Map.of("solicitudId", UUID.randomUUID(), "tipo", "REPASO", "versionCatalogo", v)).status());
        var vistas = new HashSet<String>(); original.path("palabraIds").forEach(p -> vistas.add(p.asText()));
        for (int i = 1; i < 20; i++) {
            var r = crear(a, v, "NORMAL");
            r.path("palabraIds").forEach(p -> assertTrue(vistas.add(p.asText())));
            completar(a, r);
        }
        assertEquals(60, vistas.size()); var completo = mapa(a, v);
        assertEquals(60, completo.path("completadasUnicas").asInt()); assertTrue(completo.path("repasoDisponible").asBoolean());
        var repaso = crear(a, v, "REPASO"); completar(a, repaso);
        assertEquals(completo, mapa(a, v)); assertEquals(20, mapa(a, v).path("bloques").size());
        assertEquals(guardado, pedir("GET", ruta(a) + "/recorridos/" + id, null).cuerpo());
    }
    @Test void ampliarNoConvierteNiDescartaUnActivoDeOtraVersion() throws Exception {
        UUID a = UUID.randomUUID(); var r = crear(a, "prueba-3-v1", "NORMAL");
        var respuesta = pedir("GET", ruta(a) + "/mapa?version=provisional-60-v1", null);
        assertEquals(409, respuesta.status()); assertEquals("ACTIVO_INCOMPATIBLE", respuesta.cuerpo().path("codigo").asText());
        assertEquals(r, asignado(mapa(a, "prueba-3-v1"), 1));
    }

    @Test void catalogo150RealIntegroSinCambiarLasVersionesTresYSesenta() throws Exception {
        var tres = pedir("GET", "/api/v1/catalogo?version=prueba-3-v1", null).cuerpo();
        var sesenta = pedir("GET", "/api/v1/catalogo?version=provisional-60-v1", null).cuerpo();
        var total = pedir("GET", "/api/v1/catalogo?version=catalogo-150-v1", null);
        assertEquals(200, total.status()); assertEquals(150, total.cuerpo().path("palabras").size());
        var ids = new HashSet<String>(); var palabras = new HashMap<String, JsonNode>();
        total.cuerpo().path("palabras").forEach(p -> {
            assertTrue(ids.add(p.path("palabraId").asText())); palabras.put(p.path("palabraId").asText(), p);
            assertEquals("catalogo-150-v1", p.path("versionCatalogo").asText());
            assertTrue(p.path("imagenClave").asText().startsWith("openmoji_"));
        });
        assertEquals("Fotoğraf makinesi", palabras.get("camara").path("apoyoTurco").asText());
        assertEquals("yıldırım", palabras.get("rayo").path("apoyoTurco").asText());
        assertEquals("El arroz se usa como alimento.", palabras.get("arroz").path("explicacion").asText());
        assertEquals(tres, pedir("GET", "/api/v1/catalogo?version=prueba-3-v1", null).cuerpo());
        assertEquals(sesenta, pedir("GET", "/api/v1/catalogo?version=provisional-60-v1", null).cuerpo());
    }
    @Test void integra150ReutilizaTriosTresYSesentaLiberaDescarteYCompleta50SinNodo51() throws Exception {
        UUID a = UUID.randomUUID(); String v = "catalogo-150-v1";
        var primero = crear(a, "prueba-3-v1", "NORMAL"); completar(a, primero);
        var segundo = crear(a, "provisional-60-v1", "NORMAL"); completar(a, segundo);
        var viejo1 = pedir("GET", ruta(a)+"/recorridos/"+primero.path("recorridoId").asText(), null).cuerpo();
        var viejo2 = pedir("GET", ruta(a)+"/recorridos/"+segundo.path("recorridoId").asText(), null).cuerpo();
        var descartado = crear(a, "provisional-60-v1", "NORMAL"); cerrar(a, descartado, "descubrir");
        assertEquals(204, pedir("DELETE", ruta(a)+"/recorridos/"+descartado.path("recorridoId").asText(), null).status());
        var inicial = mapa(a, v); assertEquals(50, inicial.path("bloques").size());
        assertEquals(6, inicial.path("completadasUnicas").asInt());
        assertEquals(viejo1, asignado(inicial, 1)); assertEquals(viejo2, asignado(inicial, 2));
        for (int i=2; i<50; i++) assertTrue(inicial.path("bloques").get(i).path("asignacion").isNull());
        var vistas = new HashSet<String>();
        primero.path("palabraIds").forEach(p -> assertTrue(vistas.add(p.asText())));
        segundo.path("palabraIds").forEach(p -> assertTrue(vistas.add(p.asText())));
        for (int i=2; i<50; i++) {
            var r = crear(a,v,"NORMAL");
            r.path("palabraIds").forEach(p -> assertTrue(vistas.add(p.asText()))); completar(a,r);
        }
        assertEquals(150, vistas.size()); var completo = mapa(a,v);
        assertEquals(150, completo.path("completadasUnicas").asInt()); assertTrue(completo.path("repasoDisponible").asBoolean());
        var repaso = crear(a,v,"REPASO"); completar(a,repaso);
        assertEquals(completo, mapa(a,v)); assertEquals(50, mapa(a,v).path("bloques").size());
        assertEquals(viejo1, asignado(mapa(a,v),1)); assertEquals(viejo2, asignado(mapa(a,v),2));
    }
    @Test void activoSesentaImpideCambioA150SinDescarteOConversionImplicita() throws Exception {
        UUID a = UUID.randomUUID(); var activo = crear(a,"provisional-60-v1","NORMAL");
        cerrar(a,activo,"descubrir");
        var r = pedir("GET", ruta(a)+"/mapa?version=catalogo-150-v1", null);
        assertEquals(409,r.status()); assertEquals("ACTIVO_INCOMPATIBLE",r.cuerpo().path("codigo").asText());
        assertEquals(activo.path("recorridoId"),asignado(mapa(a,"provisional-60-v1"),1).path("recorridoId"));
        assertEquals(1,asignado(mapa(a,"provisional-60-v1"),1).path("etapasConfirmadas").size());
    }

    @Test void getSinHistoriaNoCreaAprendizSolicitudSorteoNiPresupuesto() throws Exception {
        UUID a = UUID.randomUUID(); String version = fixture(6, List.of());
        long presupuesto = sql.queryForObject("SELECT COUNT(*) FROM presupuesto_groq", Long.class);
        var uno = mapa(a, version); var dos = mapa(a, version); assertEquals(uno, dos);
        assertEquals(2, uno.path("bloques").size());
        assertEquals("DISPONIBLE", uno.path("bloques").get(0).path("estado").asText());
        assertEquals("BLOQUEADO", uno.path("bloques").get(1).path("estado").asText());
        uno.path("bloques").forEach(b -> assertTrue(b.path("asignacion").isNull()));
        assertFalse(uno.toString().contains("Ficha sintética"));
        assertEquals(0, uno.path("completadasUnicas").asInt());
        for (String tabla : List.of("aprendices", "recorridos", "solicitudes_inicio")) {
            assertEquals(0L, sql.queryForObject("SELECT COUNT(*) FROM " + tabla + " WHERE " + (tabla.equals("aprendices") ? "id" : "aprendiz_id") + "=?", Long.class, a.toString()));
        }
        assertEquals(presupuesto, sql.queryForObject("SELECT COUNT(*) FROM presupuesto_groq", Long.class));
    }
    @Test void activoConservaIdentidadOrdenEtapasYResumenSinRespuestasDeCorreccion() throws Exception {
        UUID a = UUID.randomUUID(); String version = fixture(6, List.of()); var r = crear(a, version, "NORMAL");
        cerrar(a, r, "descubrir"); var m = mapa(a, version);
        assertEquals("EN_CURSO", m.path("bloques").get(0).path("estado").asText());
        var real = pedir("GET", ruta(a) + "/recorridos/" + r.path("recorridoId").asText(), null);
        assertEquals(real.cuerpo(), asignado(m, 1));
        var resumen = m.path("bloques").get(0).path("asignacion").path("palabras");
        assertEquals(3, resumen.size());
        for (int i = 0; i < 3; i++) assertEquals(r.path("palabraIds").get(i), resumen.get(i).path("palabraId"));
        assertFalse(m.toString().contains("respuestaEsperadaId")); assertFalse(m.toString().contains("opciones"));
        assertTrue(m.path("bloques").get(1).path("asignacion").isNull());
        assertEquals(1, sql.queryForObject("SELECT orden_mapa FROM recorridos WHERE id=?", Integer.class, r.path("recorridoId").asText()));
    }
    @Test void ordenPersistidoNoCambiaSiElRelojDelSegundoRecorridoEsAnterior() throws Exception {
        UUID a = UUID.randomUUID(); String version = fixture(6, List.of()); var uno = crear(a, version, "NORMAL"); completar(a, uno);
        var original = asignado(mapa(a, version), 1); var dos = crear(a, version, "NORMAL");
        sql.update("UPDATE recorridos SET creado_en='2000-01-01 00:00:00' WHERE id=?", dos.path("recorridoId").asText());
        var activo = mapa(a, version); assertEquals(original, asignado(activo, 1));
        assertEquals(dos.path("recorridoId"), asignado(activo, 2).path("recorridoId"));
        completar(a, dos); var m = mapa(a, version);
        assertEquals(original, asignado(m, 1)); assertEquals(6, m.path("completadasUnicas").asInt());
        assertEquals(2, m.path("bloques").size()); assertTrue(m.path("repasoDisponible").asBoolean());
        assertEquals(2, sql.queryForObject("SELECT orden_mapa FROM recorridos WHERE id=?", Integer.class, dos.path("recorridoId").asText()));
    }
    @Test void descarteLiberaLaMismaPosicionSinMoverElNodoCompletado() throws Exception {
        UUID a = UUID.randomUUID(); String version = fixture(6, List.of()); var uno = crear(a, version, "NORMAL"); completar(a, uno);
        var original = asignado(mapa(a, version), 1); var dos = crear(a, version, "NORMAL"); cerrar(a, dos, "descubrir");
        assertEquals(204, pedir("DELETE", ruta(a) + "/recorridos/" + dos.path("recorridoId").asText(), null).status());
        var libre = mapa(a, version); assertEquals(original, asignado(libre, 1));
        assertEquals(2, libre.path("bloques").get(1).path("numero").asInt());
        assertEquals("DISPONIBLE", libre.path("bloques").get(1).path("estado").asText());
        assertTrue(libre.path("bloques").get(1).path("asignacion").isNull());
        var nuevo = crear(a, version, "NORMAL"); assertNotEquals(dos.path("recorridoId"), nuevo.path("recorridoId"));
        assertEquals(2, sql.queryForObject("SELECT orden_mapa FROM recorridos WHERE id=?", Integer.class, nuevo.path("recorridoId").asText()));
        assertEquals(original, asignado(mapa(a, version), 1));
    }
    @Test void repasoActivoYCompletadoNoAgreganNodosNiAlteranElNormal() throws Exception {
        UUID a = UUID.randomUUID(); String version = "prueba-3-v1"; var r = crear(a, version, "NORMAL"); completar(a, r);
        var original = mapa(a, version); var repaso = crear(a, version, "REPASO"); cerrar(a, repaso, "descubrir");
        var activo = mapa(a, version); assertEquals(original.path("bloques"), activo.path("bloques"));
        assertEquals(repaso.path("recorridoId"), activo.path("repasoActivo").path("recorrido").path("recorridoId"));
        assertTrue(activo.path("repasoDisponible").asBoolean()); assertEquals(3, activo.path("completadasUnicas").asInt());
        assertNull(sql.queryForObject("SELECT orden_mapa FROM recorridos WHERE id=?", Integer.class, repaso.path("recorridoId").asText()));
        cerrar(a, repaso, "con_apoyo"); cerrar(a, repaso, "menos_apoyo");
        assertEquals(original, mapa(a, version));
    }
    @Test void versionAmpliadaConservaTrioAnteriorPeroNoPermiteCambiarUnActivo() throws Exception {
        UUID a = UUID.randomUUID(); var previo = crear(a, "prueba-3-v1", "NORMAL");
        String version = fixture(6, List.of("pan", "manzana", "pera"));
        var conflicto = pedir("GET", ruta(a) + "/mapa?version=" + version, null);
        assertEquals(409, conflicto.status()); assertEquals("ACTIVO_INCOMPATIBLE", conflicto.cuerpo().path("codigo").asText());
        completar(a, previo);
        var antes = pedir("GET", ruta(a) + "/recorridos/" + previo.path("recorridoId").asText(), null);
        var m = mapa(a, version);
        assertEquals(antes.cuerpo(), asignado(m, 1)); assertEquals("prueba-3-v1", asignado(m, 1).path("versionCatalogo").asText());
        assertEquals(3, m.path("completadasUnicas").asInt()); assertEquals("DISPONIBLE", m.path("bloques").get(1).path("estado").asText());
        var segundo = crear(a, version, "NORMAL");
        segundo.path("palabraIds").forEach(id -> assertFalse(Set.of("pan", "manzana", "pera").contains(id.asText())));
        assertEquals(antes, pedir("GET", ruta(a) + "/recorridos/" + previo.path("recorridoId").asText(), null));
    }
    @Test void versionConSolapamientoParcialDevuelveConflictoSinReescribirHistoria() throws Exception {
        UUID a = UUID.randomUUID(); var r = crear(a, "prueba-3-v1", "NORMAL"); completar(a, r);
        String version = fixture(3, List.of("pan"));
        var before = pedir("GET", ruta(a) + "/recorridos/" + r.path("recorridoId").asText(), null);
        var conflicto = pedir("GET", ruta(a) + "/mapa?version=" + version, null);
        assertEquals(409, conflicto.status()); assertEquals("MAPA_INCOMPATIBLE", conflicto.cuerpo().path("codigo").asText());
        assertEquals(before, pedir("GET", ruta(a) + "/recorridos/" + r.path("recorridoId").asText(), null));
        assertEquals(3L, sql.queryForObject("SELECT COUNT(*) FROM cierres_etapa WHERE recorrido_id=?", Long.class, r.path("recorridoId").asText()));
    }
    @Test void normalEscritoPorEjecutableAntiguoSinOrdenNoSeCamuflaEnElMapa() throws Exception {
        UUID a = UUID.randomUUID(); var r = crear(a, "prueba-3-v1", "NORMAL"); completar(a, r);
        sql.update("UPDATE recorridos SET orden_mapa=NULL WHERE id=?", r.path("recorridoId").asText());
        var conflicto = pedir("GET", ruta(a) + "/mapa?version=prueba-3-v1", null);
        assertEquals(409, conflicto.status()); assertEquals("MAPA_INCOMPATIBLE", conflicto.cuerpo().path("codigo").asText());
        assertEquals("COMPLETADO", pedir("GET", ruta(a) + "/recorridos/" + r.path("recorridoId").asText(), null).cuerpo().path("estado").asText());
    }
    @Test void validaVersionUuidYPropiedadSinExponerElRecorridoAjeno() throws Exception {
        UUID a = UUID.randomUUID(); var r = crear(a, "prueba-3-v1", "NORMAL");
        var otro = mapa(UUID.randomUUID(), "prueba-3-v1");
        assertFalse(otro.toString().contains(r.path("recorridoId").asText()));
        assertEquals(400, pedir("GET", "/api/v1/aprendices/no-uuid/mapa?version=prueba-3-v1", null).status());
        assertEquals(400, pedir("GET", ruta(a) + "/mapa", null).status());
        assertEquals(409, pedir("GET", ruta(a) + "/mapa?version=PRUEBA-3-V1", null).status());
        String diez = fixture(10, List.of()); assertEquals(409, pedir("GET", ruta(UUID.randomUUID()) + "/mapa?version=" + diez, null).status());
    }
    @Test void cincuentaRecorridosRealesSobreFixture150NoRepitenPalabrasNiProducenNodo51() throws Exception {
        UUID a = UUID.randomUUID(); String version = fixture(150, List.of()); var vistos = new HashSet<String>();
        assertEquals(50, mapa(a, version).path("bloques").size());
        for (int numero = 1; numero <= 50; numero++) {
            var r = crear(a, version, "NORMAL");
            r.path("palabraIds").forEach(id -> assertTrue(vistos.add(id.asText())));
            completar(a, r);
            var actual = mapa(a, version);
            assertEquals(numero * 3, actual.path("completadasUnicas").asInt());
            assertEquals(r.path("recorridoId"), asignado(actual, numero).path("recorridoId"));
            assertEquals(numero, sql.queryForObject("SELECT orden_mapa FROM recorridos WHERE id=?", Integer.class, r.path("recorridoId").asText()));
        }
        var completo = mapa(a, version); assertEquals(150, vistos.size()); assertTrue(completo.path("repasoDisponible").asBoolean());
        assertEquals(50, completo.path("bloques").size());
        var repaso = crear(a, version, "REPASO"); assertEquals(completo.path("bloques"), mapa(a, version).path("bloques"));
        assertEquals(repaso.path("recorridoId"), mapa(a, version).path("repasoActivo").path("recorrido").path("recorridoId"));
    }
    @Test void migracionV9RellenaOrdenPorAprendizSinModificarLosDatosPrevios() throws Exception {
        String tabla = "t_mapa_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        sql.execute("CREATE TABLE " + tabla + " (id VARCHAR(36) PRIMARY KEY, aprendiz_id VARCHAR(36), tipo VARCHAR(20), creado_en TIMESTAMP(6))");
        try {
            sql.update("INSERT INTO " + tabla + " VALUES ('b','u','NORMAL','2026-01-02'),('a','u','NORMAL','2026-01-01'),('r','u','REPASO','2025-01-01'),('c','v','NORMAL','2020-01-01')");
            var before = sql.queryForList("SELECT id,aprendiz_id,tipo,creado_en FROM " + tabla + " ORDER BY id");
            String script;
            try (var input = Objects.requireNonNull(getClass().getResourceAsStream("/db/migration/V9__orden_mapa.sql"))) {
                script = new String(input.readAllBytes(), StandardCharsets.UTF_8).replaceAll("(?m)^\\s*--.*$", "")
                        .replace("recorridos", tabla).replace("uq_orden_mapa", "uq_" + tabla).replace("ck_orden_mapa", "ck_" + tabla);
            }
            for (String statement : script.split(";")) if (!statement.isBlank()) sql.execute(statement);
            assertEquals(before, sql.queryForList("SELECT id,aprendiz_id,tipo,creado_en FROM " + tabla + " ORDER BY id"));
            assertEquals(1, sql.queryForObject("SELECT orden_mapa FROM " + tabla + " WHERE id='a'", Integer.class));
            assertEquals(2, sql.queryForObject("SELECT orden_mapa FROM " + tabla + " WHERE id='b'", Integer.class));
            assertEquals(1, sql.queryForObject("SELECT orden_mapa FROM " + tabla + " WHERE id='c'", Integer.class));
            assertNull(sql.queryForObject("SELECT orden_mapa FROM " + tabla + " WHERE id='r'", Integer.class));
            assertThrows(DataIntegrityViolationException.class, () -> sql.update("INSERT INTO " + tabla + " VALUES ('d','u','NORMAL','2026-01-03',1)"));
        } finally { sql.execute("DROP TABLE " + tabla); }
    }
    @Test void consultaConcurrenteConInicioYDescarteNoDevuelveColeccionesParciales() throws Exception {
        UUID a = UUID.randomUUID(); String version = fixture(6, List.of());
        try (var pool = Executors.newFixedThreadPool(2)) {
            var escritor = pool.submit(() -> {
                for (int i = 0; i < 8; i++) {
                    var r = crear(a, version, "NORMAL");
                    assertEquals(204, pedir("DELETE", ruta(a) + "/recorridos/" + r.path("recorridoId").asText(), null).status());
                }
                return null;
            });
            var lector = pool.submit(() -> {
                for (int i = 0; i < 24; i++) {
                    var m = mapa(a, version); var b = m.path("bloques").get(0);
                    assertEquals(2, m.path("bloques").size()); assertEquals(0, m.path("completadasUnicas").asInt());
                    if (b.path("estado").asText().equals("EN_CURSO")) {
                        assertEquals(3, b.path("asignacion").path("palabras").size());
                        assertEquals(3, b.path("asignacion").path("recorrido").path("palabraIds").size());
                    } else { assertEquals("DISPONIBLE", b.path("estado").asText()); assertTrue(b.path("asignacion").isNull()); }
                }
                return null;
            });
            escritor.get(45, TimeUnit.SECONDS); lector.get(45, TimeUnit.SECONDS);
        }
    }
}
