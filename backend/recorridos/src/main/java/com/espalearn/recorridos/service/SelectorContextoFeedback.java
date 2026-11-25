package com.espalearn.recorridos.service;

import com.espalearn.recorridos.dto.CierreEtapaRequest.Resultado;
import com.espalearn.recorridos.model.Palabra;
import java.util.List;
import java.util.Optional;

/** Elige qué reforzar a partir de un cierre confirmado y su catálogo, sin consultar servicios externos. */
public final class SelectorContextoFeedback {
    private SelectorContextoFeedback() { }

    /** Una opción elegida no nula describe una confusión; en otro caso es un refuerzo. */
    public record Contexto(String palabra, String opcionElegida, String datoEditorial) { }

    /** Las listas deben respetar el orden del lote; vacío indica que corresponde el mensaje local. */
    public static Optional<Contexto> seleccionar(String etapa, List<Palabra> lote, List<Resultado> resultados) {
        boolean descubrir = "descubrir".equals(etapa);
        if ((!descubrir && !"con_apoyo".equals(etapa) && !"menos_apoyo".equals(etapa))
                || lote == null || resultados == null || lote.isEmpty() || lote.size() != resultados.size()) {
            return Optional.empty();
        }

        Contexto refuerzo = null;
        Contexto primeraConfusion = null;
        boolean hayConfusion = false;
        for (int i = 0; i < lote.size(); i++) {
            Palabra palabra = lote.get(i);
            Resultado resultado = resultados.get(i);
            if (palabra == null || resultado == null || !tieneTexto(resultado.palabraId())
                    || !resultado.palabraId().equals(palabra.getPalabraId())) {
                return Optional.empty();
            }

            String elegidaId = resultado.opcionElegidaId();
            String objetivo = palabra.getTextoEspanol();
            String dato = palabra.getExplicacion();
            boolean tieneDato = tieneTexto(objetivo) && tieneTexto(dato);
            if (descubrir) {
                if (elegidaId != null) { return Optional.empty(); }
            } else {
                String elegida = textoOpcion(palabra, elegidaId);
                String esperadaId = palabra.getRespuestaEsperadaId();
                if (!tieneTexto(elegida) || !tieneTexto(textoOpcion(palabra, esperadaId))) {
                    return Optional.empty();
                }
                if (!hayConfusion && !elegidaId.equals(esperadaId)) {
                    hayConfusion = true;
                    // No sustituir la primera confusión por otro caso si le falta un dato editorial.
                    if (tieneDato) { primeraConfusion = new Contexto(objetivo, elegida, dato); }
                }
            }

            if (refuerzo == null && tieneDato) { refuerzo = new Contexto(objetivo, null, dato); }
        }
        return Optional.ofNullable(hayConfusion ? primeraConfusion : refuerzo);
    }

    private static String textoOpcion(Palabra palabra, String opcionId) {
        if (!tieneTexto(opcionId)) { return null; }
        if (opcionId.equals(palabra.getOpcionUnoId())) { return palabra.getOpcionUnoTexto(); }
        if (opcionId.equals(palabra.getOpcionDosId())) { return palabra.getOpcionDosTexto(); }
        return null;
    }

    private static boolean tieneTexto(String texto) { return texto != null && !texto.isBlank(); }
}
