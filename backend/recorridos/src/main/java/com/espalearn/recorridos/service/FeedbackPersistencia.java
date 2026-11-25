package com.espalearn.recorridos.service;

import com.espalearn.recorridos.dto.CierreEtapaRequest.Resultado;
import com.espalearn.recorridos.dto.FeedbackResponse;
import com.espalearn.recorridos.dto.FeedbackResponse.*;
import com.espalearn.recorridos.model.CierreEtapa;
import com.espalearn.recorridos.model.Recorrido;
import com.espalearn.recorridos.repository.*;
import com.espalearn.recorridos.service.GeneradorFeedback.Borrador;
import com.espalearn.recorridos.service.SelectorContextoFeedback.Contexto;
import java.time.Duration;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Transacciones cortas: reserva y finalización no abarcan la llamada externa. */
@Service
public class FeedbackPersistencia {
    private static final String VERSION = "feedback-v1";
    private static final String GENERICO = "¡Etapa completada! Puedes seguir practicando.";
    private static final long VIGENCIA_MS = Duration.ofSeconds(90).toMillis();
    private static final Set<String> ETAPAS = Set.of("descubrir", "con_apoyo", "menos_apoyo");
    private static final TypeReference<List<Resultado>> TIPO_RESULTADOS = new TypeReference<>() { };
    private final AprendizRepository aprendices;
    private final RecorridoRepository recorridos;
    private final CierreEtapaRepository cierres;
    private final JdbcTemplate sql;
    private final ObjectMapper json;

    public FeedbackPersistencia(AprendizRepository aprendices, RecorridoRepository recorridos,
            CierreEtapaRepository cierres, JdbcTemplate sql, ObjectMapper json) {
        this.aprendices = aprendices;
        this.recorridos = recorridos;
        this.cierres = cierres;
        this.sql = sql;
        this.json = json;
    }

    record Reserva(FeedbackResponse respuesta, String cierreId, Contexto contexto) { }
    private record Cierre(Recorrido recorrido, CierreEtapa etapa) { }
    private record Registro(String estado, String texto, Long venceMs) { }

    @Transactional(readOnly = true, timeout = 5)
    public FeedbackResponse leer(UUID aprendiz, UUID recorrido, String etapa) {
        Cierre cierre = cierreConfirmado(aprendiz, recorrido, etapa);
        return consultar(cierre.etapa().getId()).map(r -> respuesta(r, System.currentTimeMillis()))
                .orElseGet(() -> local(Estado.SIN_GENERAR, alternativa(contexto(cierre).orElse(null))));
    }

    @Transactional(timeout = 5)
    public Reserva reservar(UUID aprendiz, UUID recorrido, String etapa, boolean proveedorDisponible) {
        // Primera operación SQL: la misma exclusión por aprendiz que usa F2. No abrir snapshot antes del bloqueo.
        bloquear(aprendiz);
        Cierre cierre = cierreConfirmado(aprendiz, recorrido, etapa);
        String id = cierre.etapa().getId();
        var anterior = consultar(id);
        long ahora = System.currentTimeMillis();
        if (anterior.isPresent()) {
            var vigente = anterior.get();
            if (vencido(vigente, ahora)) { marcarLocal(id); }
            return new Reserva(respuesta(vigente, ahora), id, null);
        }

        Contexto contexto = contexto(cierre).orElse(null);
        String texto = alternativa(contexto);
        if (!proveedorDisponible) { return new Reserva(local(Estado.DISPONIBLE, texto), id, null); }
        boolean generar = contexto != null;
        sql.update("""
                INSERT INTO feedback_etapa (cierre_id, version_prompt, estado, texto, creado_ms, vence_ms)
                VALUES (?, ?, ?, ?, ?, ?)
                """, id, VERSION, generar ? "GENERANDO" : "LOCAL", texto, ahora, generar ? ahora + VIGENCIA_MS : null);
        return new Reserva(local(generar ? Estado.GENERANDO : Estado.DISPONIBLE, texto), id, contexto);
    }

    @Transactional(timeout = 5)
    public FeedbackResponse finalizar(UUID aprendiz, String cierreId, Optional<Borrador> borrador) {
        bloquear(aprendiz);
        // El recorrido pudo descartarse mientras el proveedor estaba fuera de transacción.
        var registro = consultar(cierreId).orElseThrow(FeedbackPersistencia::ausencia);
        long ahora = System.currentTimeMillis();
        if (vencido(registro, ahora)) { marcarLocal(cierreId); }
        if (!"GENERANDO".equals(registro.estado()) || vencido(registro, ahora)) {
            return respuesta(registro, ahora);
        }
        var valido = borrador.filter(b -> util(b.texto(), 200) && util(b.modelo(), 100));
        if (valido.isPresent()) {
            var frase = valido.get();
            sql.update("""
                    UPDATE feedback_etapa SET estado = 'GROQ', texto = ?, modelo = ?, vence_ms = NULL
                    WHERE cierre_id = ? AND version_prompt = ?
                    """, frase.texto(), frase.modelo(), cierreId, VERSION);
            return new FeedbackResponse(Estado.DISPONIBLE, Origen.GROQ, frase.texto(), VERSION);
        }
        marcarLocal(cierreId);
        return local(Estado.DISPONIBLE, registro.texto());
    }

    private void marcarLocal(String cierreId) {
        sql.update("""
                UPDATE feedback_etapa SET estado = 'LOCAL', vence_ms = NULL
                WHERE cierre_id = ? AND version_prompt = ?
                """, cierreId, VERSION);
    }

    private static boolean vencido(Registro registro, long ahora) {
        return "GENERANDO".equals(registro.estado()) && ahora >= registro.venceMs();
    }

    private void bloquear(UUID aprendiz) {
        aprendices.bloquear(aprendiz.toString()).orElseThrow(FeedbackPersistencia::ausencia);
    }

    private Cierre cierreConfirmado(UUID aprendiz, UUID recorrido, String etapa) {
        if (!ETAPAS.contains(etapa)) { throw new ReglaNegocioException("ETAPA_INVALIDA", "La etapa no existe.", false); }
        var padre = recorridos.findByIdAndAprendizId(recorrido.toString(), aprendiz.toString())
                .orElseThrow(FeedbackPersistencia::ausencia);
        var cierre = cierres.findByRecorridoIdAndEtapa(padre.getId(), etapa).orElseThrow(() ->
                new ReglaNegocioException("ETAPA_NO_CONFIRMADA", "Confirma la etapa antes de pedir feedback.", false));
        return new Cierre(padre, cierre);
    }

    private Optional<Registro> consultar(String cierreId) {
        return sql.query("""
                SELECT estado, texto, vence_ms FROM feedback_etapa WHERE cierre_id = ? AND version_prompt = ?
                """, (rs, i) -> new Registro(rs.getString("estado"), rs.getString("texto"), rs.getObject("vence_ms", Long.class)),
                cierreId, VERSION).stream().findFirst();
    }

    private Optional<Contexto> contexto(Cierre cierre) {
        try {
            var contenido = json.readTree(cierre.etapa().getResultadosJson());
            // Formato persistido por F2: [versionCatalogo, etapa, resultados].
            if (!contenido.isArray() || contenido.size() != 3 || !contenido.path(2).isArray()
                    || !cierre.recorrido().getVersionCatalogo().equals(contenido.path(0).stringValue())
                    || !cierre.etapa().getEtapa().equals(contenido.path(1).stringValue())) { return Optional.empty(); }
            List<Resultado> resultados = json.readValue(contenido.path(2).toString(), TIPO_RESULTADOS);
            return SelectorContextoFeedback.seleccionar(cierre.etapa().getEtapa(), cierre.recorrido().getPalabras(), resultados);
        } catch (JacksonException e) {
            return Optional.empty();
        }
    }

    private static FeedbackResponse respuesta(Registro registro, long ahora) {
        return switch (registro.estado()) {
            case "GROQ" -> new FeedbackResponse(Estado.DISPONIBLE, Origen.GROQ, registro.texto(), VERSION);
            case "GENERANDO" -> local(ahora < registro.venceMs() ? Estado.GENERANDO : Estado.DISPONIBLE, registro.texto());
            default -> local(Estado.DISPONIBLE, registro.texto());
        };
    }

    private static String alternativa(Contexto contexto) {
        return contexto != null && util(contexto.datoEditorial(), 500) ? contexto.datoEditorial() : GENERICO;
    }

    private static boolean util(String texto, int max) {
        return texto != null && !texto.isBlank() && texto.codePointCount(0, texto.length()) <= max;
    }

    private static FeedbackResponse local(Estado estado, String texto) {
        return new FeedbackResponse(estado, Origen.LOCAL, texto, VERSION);
    }

    private static ReglaNegocioException ausencia() {
        return new ReglaNegocioException("RECORRIDO_NO_ENCONTRADO", "El recorrido no está disponible para esta identidad.", true);
    }
}
