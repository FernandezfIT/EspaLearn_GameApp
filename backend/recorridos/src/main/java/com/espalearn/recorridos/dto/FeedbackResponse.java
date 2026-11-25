package com.espalearn.recorridos.dto;

/** Durante GENERANDO se puede mostrar la alternativa y continuar sin esperar. */
public record FeedbackResponse(Estado estado, Origen origen, String texto, String versionPrompt) {
    public enum Estado { SIN_GENERAR, GENERANDO, DISPONIBLE }
    public enum Origen { LOCAL, GROQ }
}
