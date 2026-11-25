package com.espalearn.recorridos.controller;

import com.espalearn.recorridos.dto.FeedbackResponse;
import com.espalearn.recorridos.service.FeedbackService;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/aprendices/{aprendizId}/recorridos/{recorridoId}/etapas/{etapaId}/feedback")
public class FeedbackController {
    private final FeedbackService feedback;

    public FeedbackController(FeedbackService feedback) { this.feedback = feedback; }

    @GetMapping
    public ResponseEntity<FeedbackResponse> leer(@PathVariable UUID aprendizId, @PathVariable UUID recorridoId,
            @PathVariable String etapaId) {
        return sinCache(feedback.leer(aprendizId, recorridoId, etapaId));
    }

    @PostMapping
    public ResponseEntity<FeedbackResponse> solicitar(@PathVariable UUID aprendizId, @PathVariable UUID recorridoId,
            @PathVariable String etapaId) {
        return sinCache(feedback.solicitar(aprendizId, recorridoId, etapaId));
    }

    private static ResponseEntity<FeedbackResponse> sinCache(FeedbackResponse cuerpo) {
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(cuerpo);
    }
}
