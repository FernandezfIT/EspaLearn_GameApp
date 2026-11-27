package com.espalearn.recorridos.service;

import com.espalearn.recorridos.dto.CrearRecorridoRequest;
import com.espalearn.recorridos.dto.RecorridoResponse;
import com.espalearn.recorridos.model.*;
import com.espalearn.recorridos.repository.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

/** Función: seleccionar o recuperar un lote coherente y confirmar su persistencia antes de responder. */
@Service
public class RecorridoService {
    // Dependencias: inyectadas para separar reglas, HTTP y acceso a datos, y facilitar pruebas.
    private final AprendizRepository aprendices;
    private final PalabraRepository palabras;
    private final RecorridoRepository recorridos;
    private final SolicitudInicioRepository solicitudes;
    private final JdbcTemplate sql;

    public RecorridoService(AprendizRepository aprendices, PalabraRepository palabras,
                            RecorridoRepository recorridos, SolicitudInicioRepository solicitudes, JdbcTemplate sql) {
        this.aprendices = aprendices;
        this.palabras = palabras;
        this.recorridos = recorridos;
        this.solicitudes = solicitudes;
        this.sql = sql;
    }

    // Resultado interno: diferencia 201 (nuevo) de 200 (recuperado), sin alterar el JSON F0.
    public record Inicio(RecorridoResponse recorrido, boolean creado) { }

    @Transactional(timeout = 15)
    public Inicio crearORecuperar(UUID aprendizId, CrearRecorridoRequest entrada) {
        String aprendiz = aprendizId.toString();
        String solicitud = entrada.solicitudId().toString();

        // Concurrencia: serializar por aprendiz ANTES de comprobar solicitudes o activos.
        aprendices.asegurar(aprendiz);
        aprendices.bloquear(aprendiz).orElseThrow();

        // Idempotencia: recuperar la operación original, incluso después de cerrar el recorrido.
        var previa = solicitudes.findByAprendizIdAndSolicitudId(aprendiz, solicitud);
        if (previa.isPresent()) {
            var registro = previa.get();
            if (registro.getTipo() != entrada.tipo() || !registro.getVersionCatalogo().equals(entrada.versionCatalogo())) {
                throw conflicto("SOLICITUD_INCOMPATIBLE", "La solicitud ya fue utilizada con otro contenido.");
            }
            if (registro.getRecorridoId() == null) {
                throw conflicto("SOLICITUD_DESCARTADA", "El recorrido de esta solicitud se descartó. Inicia uno nuevo.");
            }
            return new Inicio(obtener(aprendizId, UUID.fromString(registro.getRecorridoId())), false);
        }

        // Activo: un UUID de solicitud nuevo tampoco autoriza sortear otro lote compatible.
        var activo = recorridos.findByAprendizIdAndEstado(aprendiz, Recorrido.Estado.ACTIVO);
        if (activo.isPresent()) {
            Recorrido existente = activo.get();
            if (existente.getTipo() != entrada.tipo() || !existente.getVersionCatalogo().equals(entrada.versionCatalogo())) {
                throw conflicto("ACTIVO_INCOMPATIBLE", "Ya existe un recorrido activo de otro tipo o versión.");
            }
            registrar(aprendiz, solicitud, entrada, existente);
            return new Inicio(RecorridoResponse.desde(existente), false);
        }

        if (!palabras.existsByVersionCatalogo(entrada.versionCatalogo())) {
            throw conflicto("CATALOGO_INCOMPATIBLE", "La versión de catálogo solicitada no está disponible.");
        }
        var pendientes = palabras.candidatasNormales(aprendiz, entrada.versionCatalogo());
        // Repaso explícito: sólo después de cubrir TODA esta versión mediante recorridos normales.
        // El mismo bloqueo por aprendiz conserva la exclusión e idempotencia de F4.
        if (entrada.tipo() == Recorrido.Tipo.REPASO && !pendientes.isEmpty()) {
            throw conflicto("REPASO_NO_DISPONIBLE", "El repaso estará disponible al completar el catálogo.");
        }
        var candidatas = new ArrayList<>(entrada.tipo() == Recorrido.Tipo.REPASO
                ? palabras.findByVersionCatalogoOrderByPalabraId(entrada.versionCatalogo()) : pendientes);
        if (candidatas.size() < 3) {
            throw conflicto("PALABRAS_INSUFICIENTES", "No hay tres palabras elegibles para este recorrido.");
        }

        // Selección y escritura: sortear una vez, guardar el orden y asociar la solicitud atómicamente.
        Collections.shuffle(candidatas);
        var nuevo = new Recorrido(aprendiz, entrada.versionCatalogo(), entrada.tipo(), candidatas.subList(0, 3));
        if (entrada.tipo() == Recorrido.Tipo.NORMAL) {
            nuevo.asignarOrdenMapa(Math.addExact(recorridos.ultimoOrdenMapa(aprendiz), 1));
        }
        nuevo = recorridos.save(nuevo);
        registrar(aprendiz, solicitud, entrada, nuevo);
        return new Inicio(RecorridoResponse.desde(nuevo), true);
    }

    // Lecturas: no crean identidades, recorridos ni nuevas selecciones por efecto de un GET.
    @Transactional(readOnly = true)
    public Optional<RecorridoResponse> activo(UUID aprendizId) {
        return recorridos.findByAprendizIdAndEstado(aprendizId.toString(), Recorrido.Estado.ACTIVO)
                .map(RecorridoResponse::desde);
    }

    @Transactional(readOnly = true)
    public RecorridoResponse obtener(UUID aprendizId, UUID recorridoId) {
        return recorridos.findByIdAndAprendizId(recorridoId.toString(), aprendizId.toString())
                .map(RecorridoResponse::desde).orElseThrow(RecorridoService::ausencia);
    }

    @Transactional(readOnly = true)
    public RecorridoResponse consultarInicio(UUID aprendiz, UUID solicitud) {
        var registro = solicitudes.findByAprendizIdAndSolicitudId(aprendiz.toString(), solicitud.toString())
                .orElseThrow(() -> new ReglaNegocioException("INICIO_NO_REGISTRADO", "La solicitud aún no tiene un inicio confirmado.", true));
        if (registro.getRecorridoId() == null) {
            throw conflicto("SOLICITUD_DESCARTADA", "El recorrido de esta solicitud se descartó. Inicia uno nuevo.");
        }
        return obtener(aprendiz, UUID.fromString(registro.getRecorridoId()));
    }

    @Transactional(timeout = 15)
    public void descartar(UUID aprendizId, UUID recorridoId) {
        String aprendiz = aprendizId.toString();
        String id = recorridoId.toString();
        // Mismo bloqueo que inicio, cierre y feedback; validar propiedad/estado antes de escribir.
        aprendices.bloquear(aprendiz).orElseThrow(RecorridoService::ausencia);
        var recorrido = recorridos.findByIdAndAprendizId(id, aprendiz).orElseThrow(RecorridoService::ausencia);
        if (recorrido.getEstado() != Recorrido.Estado.ACTIVO) {
            throw conflicto("RECORRIDO_COMPLETADO", "No se puede descartar un recorrido completado.");
        }

        // El registro de uso de Groq no se devuelve al borrar una frase. Las solicitudes quedan invalidadas por V8.
        sql.update("""
                DELETE FROM feedback_etapa WHERE cierre_id IN
                (SELECT id FROM cierres_etapa WHERE recorrido_id = ?)
                """, id);
        sql.update("DELETE FROM cierres_etapa WHERE recorrido_id = ?", id);
        sql.update("DELETE FROM recorrido_etapas WHERE recorrido_id = ?", id);
        sql.update("DELETE FROM recorrido_palabras WHERE recorrido_id = ?", id);
        if (sql.update("DELETE FROM recorridos WHERE id = ? AND aprendiz_id = ? AND estado = 'ACTIVO'", id, aprendiz) != 1) {
            throw conflicto("DESCARTE_NO_CONFIRMADO", "No se pudo confirmar el descarte.");
        }
    }

    private static ReglaNegocioException ausencia() {
        return new ReglaNegocioException("RECORRIDO_NO_ENCONTRADO", "El recorrido no está disponible para esta identidad.", true);
    }

    // Auxiliares: registrar la misma huella de petición y centralizar los conflictos de negocio.
    private void registrar(String aprendiz, String solicitud, CrearRecorridoRequest entrada, Recorrido recorrido) {
        solicitudes.save(new SolicitudInicio(aprendiz, solicitud, entrada.tipo(),
                entrada.versionCatalogo(), recorrido.getId()));
    }
    private ReglaNegocioException conflicto(String codigo, String mensaje) {
        return new ReglaNegocioException(codigo, mensaje, false);
    }
}
