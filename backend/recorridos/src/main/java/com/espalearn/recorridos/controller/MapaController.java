package com.espalearn.recorridos.controller;

import com.espalearn.recorridos.dto.MapaResponse;
import com.espalearn.recorridos.service.MapaService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

/** Sólo lectura de los nodos reales de esta identidad demo; no inicia recorridos ni feedback. */
@RestController
@RequestMapping("/api/v1/aprendices/{aprendizId}/mapa")
public class MapaController {
    private final MapaService mapa;
    public MapaController(MapaService mapa) { this.mapa = mapa; }

    @GetMapping
    public ResponseEntity<MapaResponse> obtener(@PathVariable UUID aprendizId, @RequestParam String version) {
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(mapa.obtener(aprendizId, version));
    }
}
