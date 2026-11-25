package com.espalearn.recorridos.service;

import com.espalearn.recorridos.dto.CierreEtapaRequest.Resultado;
import com.espalearn.recorridos.model.Palabra;
import com.espalearn.recorridos.service.SelectorContextoFeedback.Contexto;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SelectorContextoFeedbackTest {
    private static final String DATO_PAN = "El pan es un alimento que se prepara con harina.";
    private static final String DATO_MANZANA = "La manzana es una fruta que crece en un árbol.";
    private static final String DATO_PERA = "La pera es una fruta que puede ser verde o amarilla.";

    @Test void descubrirRefuerzaUnaPalabraSinConfundirAusenciaDeEleccionConError() {
        var contexto = SelectorContextoFeedback.seleccionar("descubrir", lote(DATO_PAN), sinElecciones());
        assertEquals(new Contexto("Pan", null, DATO_PAN), contexto.orElseThrow());
    }

    @Test void todasCorrectasRefuerzanUnaPalabraAunqueSeHayaUsadoAyuda() {
        var contexto = SelectorContextoFeedback.seleccionar("menos_apoyo", lote(DATO_PAN), List.of(
                resultado("pan", "pan_a"), new Resultado("manzana", "manzana_b", true), resultado("pera", "pera_a")));
        assertEquals(new Contexto("Pan", null, DATO_PAN), contexto.orElseThrow());
    }

    @Test void confusionUsaPalabraEsperadaOpcionElegidaYDatoDelCatalogo() {
        var contexto = SelectorContextoFeedback.seleccionar("con_apoyo", lote(DATO_PAN), List.of(
                resultado("pan", "pan_a"), resultado("manzana", "manzana_b"), resultado("pera", "pera_b")));
        assertEquals(new Contexto("Pera", "Manzana", DATO_PERA), contexto.orElseThrow());
    }

    @Test void priorizaLaPrimeraConfusionSegunElOrdenDelLote() {
        var contexto = SelectorContextoFeedback.seleccionar("con_apoyo", lote(DATO_PAN), variasConfusiones());
        assertEquals(new Contexto("Pan", "Pera", DATO_PAN), contexto.orElseThrow());
    }

    @Test void primeraConfusionSinDatoNoSeSustituyePorOtraConfusionNiUnRefuerzo() {
        assertTrue(SelectorContextoFeedback.seleccionar("con_apoyo", lote(" "), variasConfusiones()).isEmpty());
    }

    @Test void enDescubrirTomaElPrimerDatoDisponible() {
        var contexto = SelectorContextoFeedback.seleccionar("descubrir", lote(null), sinElecciones());
        assertEquals(new Contexto("Manzana", null, DATO_MANZANA), contexto.orElseThrow());
    }

    @Test void sinDatosEditorialesNoProponeUnaLlamada() {
        var lote = List.of(palabra("pan", "Pan", "Pera", "pan_a", null),
                palabra("manzana", "Pan", "Manzana", "manzana_b", " "),
                palabra("pera", "Pera", "Manzana", "pera_a", ""));
        assertTrue(SelectorContextoFeedback.seleccionar("descubrir", lote, sinElecciones()).isEmpty());
    }

    @Test void unCierreConOtroOrdenNoMezclaRespuestasYPalabras() {
        var resultados = List.of(resultado("pan", "pan_b"), resultado("pera", "pera_b"),
                resultado("manzana", "manzana_b"));
        assertTrue(SelectorContextoFeedback.seleccionar("con_apoyo", lote(DATO_PAN), resultados).isEmpty());
    }

    @Test void unaOpcionQueNoEsDeLaCartaNoSeUsaComoConfusion() {
        var resultados = List.of(resultado("pan", "pan_a"), resultado("manzana", "manzana_b"),
                resultado("pera", "manzana_b"));
        assertTrue(SelectorContextoFeedback.seleccionar("con_apoyo", lote(DATO_PAN), resultados).isEmpty());
    }

    private static List<Resultado> sinElecciones() {
        return List.of(resultado("pan", null), resultado("manzana", null), resultado("pera", null));
    }

    private static List<Resultado> variasConfusiones() {
        return List.of(resultado("pan", "pan_b"), resultado("manzana", "manzana_b"), resultado("pera", "pera_b"));
    }

    private static Resultado resultado(String id, String opcion) { return new Resultado(id, opcion, false); }

    private static List<Palabra> lote(String datoPan) {
        return List.of(palabra("pan", "Pan", "Pera", "pan_a", datoPan),
                palabra("manzana", "Pan", "Manzana", "manzana_b", DATO_MANZANA),
                palabra("pera", "Pera", "Manzana", "pera_a", DATO_PERA));
    }

    private static Palabra palabra(String id, String opcionUno, String opcionDos, String esperada, String dato) {
        var palabra = mock(Palabra.class);
        when(palabra.getPalabraId()).thenReturn(id);
        when(palabra.getTextoEspanol()).thenReturn(esperada.endsWith("_a") ? opcionUno : opcionDos);
        when(palabra.getExplicacion()).thenReturn(dato);
        when(palabra.getOpcionUnoId()).thenReturn(id + "_a");
        when(palabra.getOpcionUnoTexto()).thenReturn(opcionUno);
        when(palabra.getOpcionDosId()).thenReturn(id + "_b");
        when(palabra.getOpcionDosTexto()).thenReturn(opcionDos);
        when(palabra.getRespuestaEsperadaId()).thenReturn(esperada);
        return palabra;
    }
}
