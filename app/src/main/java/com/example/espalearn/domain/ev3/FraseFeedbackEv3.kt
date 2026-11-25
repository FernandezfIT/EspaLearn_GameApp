package com.example.espalearn.domain.ev3

/** Texto mostrable: que exista una alternativa no significa que Groq ya terminó. */
data class FraseFeedbackEv3(val origen: OrigenFeedback, val texto: String) {
    init {
        require(texto.isNotBlank() && texto.codePointCount(0, texto.length) <= 500)
    }
}
