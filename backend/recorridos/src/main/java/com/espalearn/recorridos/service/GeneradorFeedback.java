package com.espalearn.recorridos.service;

import com.espalearn.recorridos.service.SelectorContextoFeedback.Contexto;
import java.util.Optional;

/** Puerto de generación. La ausencia de borrador conserva el mensaje editorial. */
public interface GeneradorFeedback {
    Optional<Borrador> generar(Contexto contexto);

    default boolean disponible() { return true; }

    record Borrador(String texto, String modelo) { }
}
