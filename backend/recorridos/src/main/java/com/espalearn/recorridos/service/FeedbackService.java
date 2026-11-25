package com.espalearn.recorridos.service;

import com.espalearn.recorridos.dto.FeedbackResponse;
import com.espalearn.recorridos.service.GeneradorFeedback.Borrador;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Coordina la petición opcional fuera de las transacciones de avance y de feedback. */
@Service
public class FeedbackService {
    private final FeedbackPersistencia persistencia;
    private final ObjectProvider<GeneradorFeedback> proveedores;

    public FeedbackService(FeedbackPersistencia persistencia, ObjectProvider<GeneradorFeedback> proveedores) {
        this.persistencia = persistencia;
        this.proveedores = proveedores;
    }

    public FeedbackResponse leer(UUID aprendiz, UUID recorrido, String etapa) {
        return persistencia.leer(aprendiz, recorrido, etapa);
    }

    @Transactional(propagation = Propagation.NEVER)
    public FeedbackResponse solicitar(UUID aprendiz, UUID recorrido, String etapa) {
        var proveedor = proveedores.getIfAvailable();
        var reserva = persistencia.reservar(aprendiz, recorrido, etapa, proveedor != null && proveedor.disponible());
        if (reserva.contexto() == null) { return reserva.respuesta(); }

        Optional<Borrador> borrador;
        try {
            borrador = proveedor.generar(reserva.contexto());
        } catch (RuntimeException e) {
            // No devolver mensajes del proveedor ni repetir un intento que pudo haber consumido cuota.
            borrador = Optional.empty();
        }
        return persistencia.finalizar(aprendiz, reserva.cierreId(), borrador);
    }
}
