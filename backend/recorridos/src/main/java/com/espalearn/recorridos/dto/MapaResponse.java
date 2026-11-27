package com.espalearn.recorridos.dto;

import com.espalearn.recorridos.model.Palabra;
import com.espalearn.recorridos.model.Recorrido;
import java.util.List;

/** Lectura del camino real: los nodos futuros nunca llevan selección ni respuestas de cartas. */
public record MapaResponse(String versionCatalogo, int totalPalabras, int completadasUnicas,
                           boolean primerRecorridoCompletado, List<Bloque> bloques,
                           boolean repasoDisponible, Asignacion repasoActivo) {
    public enum EstadoBloque { COMPLETADO, EN_CURSO, DISPONIBLE, BLOQUEADO }
    public record PalabraMapa(String palabraId, String textoEspanol, String imagenClave) {
        public static PalabraMapa desde(Palabra palabra) {
            return new PalabraMapa(palabra.getPalabraId(), palabra.getTextoEspanol(), palabra.getImagenClave());
        }
    }
    public record Asignacion(RecorridoResponse recorrido, List<PalabraMapa> palabras) {
        public static Asignacion desde(Recorrido recorrido) {
            return new Asignacion(RecorridoResponse.desde(recorrido),
                    recorrido.getPalabras().stream().map(PalabraMapa::desde).toList());
        }
    }
    public record Bloque(int numero, EstadoBloque estado, Asignacion asignacion) { }
}
