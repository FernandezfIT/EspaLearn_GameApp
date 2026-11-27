package com.espalearn.recorridos.service;

import com.espalearn.recorridos.dto.MapaResponse.*;
import com.espalearn.recorridos.model.*;
import com.espalearn.recorridos.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Reglas de proyección con objetos de dominio reales; no atribuirles garantías SQL. */
@ExtendWith(MockitoExtension.class)
class MapaServiceTest {
    @Mock PalabraRepository palabras;
    @Mock RecorridoRepository recorridos;
    @InjectMocks MapaService servicio;
    final UUID aprendiz = UUID.randomUUID();
    final String version = "mapa-test-v1";

    private List<Palabra> catalogo(int cantidad) {
        var lista = new ArrayList<Palabra>();
        for (int i = 0; i < cantidad; i++) {
            Palabra p = mock(Palabra.class);
            lenient().when(p.getPalabraId()).thenReturn("p" + i);
            // Metadatos de fixture: algunos casos sólo consultan el catálogo aún sin asignación.
            lenient().when(p.contenidoCompleto()).thenReturn(true);
            lenient().when(p.getTextoEspanol()).thenReturn("Palabra sintética " + i);
            lenient().when(p.getImagenClave()).thenReturn("imagen_sintetica_" + i);
            lista.add(p);
        }
        when(palabras.findByVersionCatalogoOrderByPalabraId(version)).thenReturn(lista);
        return lista;
    }
    private Recorrido recorrido(List<Palabra> lote, Recorrido.Tipo tipo, String v, int etapas) {
        var r = new Recorrido(aprendiz.toString(), v, tipo, lote);
        for (String etapa : List.of("descubrir", "con_apoyo", "menos_apoyo").subList(0, etapas)) r.confirmar(etapa);
        return r;
    }
    private Recorrido normal(List<Palabra> lote, int etapas) { return recorrido(lote, Recorrido.Tipo.NORMAL, version, etapas); }
    private void historia(Recorrido... lista) {
        int orden = 0;
        for (var r : lista) {
            if (r.getTipo() == Recorrido.Tipo.NORMAL) r.asignarOrdenMapa(++orden);
        }
        when(recorridos.findByAprendizIdOrderByOrdenMapaAscIdAsc(aprendiz.toString())).thenReturn(List.of(lista));
    }
    private void rechaza(String codigo) {
        assertEquals(codigo, assertThrows(ReglaNegocioException.class, () -> servicio.obtener(aprendiz, version)).getCodigo());
        verify(recorridos, never()).save(any());
    }

    @Test void catalogoAusenteNoConsultaNiCreaHistoria() {
        rechaza("CATALOGO_INCOMPATIBLE");
        verify(recorridos, never()).findByAprendizIdOrderByOrdenMapaAscIdAsc(anyString());
    }
    @Test void diezEntradasNoSeConviertenEnTresNodosYUnaPalabraPerdida() {
        catalogo(10); rechaza("CATALOGO_INCOMPATIBLE");
    }
    @Test void sinHistorialSoloElPrimerNodoEstaDisponibleYNoTienePalabras() {
        catalogo(6); historia();
        var mapa = servicio.obtener(aprendiz, version);
        assertEquals(0, mapa.completadasUnicas());
        assertFalse(mapa.primerRecorridoCompletado());
        assertFalse(mapa.repasoDisponible());
        assertEquals(List.of(EstadoBloque.DISPONIBLE, EstadoBloque.BLOQUEADO), mapa.bloques().stream().map(Bloque::estado).toList());
        assertTrue(mapa.bloques().stream().allMatch(b -> b.asignacion() == null));
        verify(recorridos, never()).save(any());
    }
    @Test void activoMantieneIdOrdenYPrefijoDeEtapasSinAsignarElFuturo() {
        var c = catalogo(6); var lote = List.of(c.get(2), c.get(0), c.get(1));
        var activo = normal(lote, 1); historia(activo);
        var mapa = servicio.obtener(aprendiz, version);
        var primero = mapa.bloques().getFirst();
        assertEquals(EstadoBloque.EN_CURSO, primero.estado());
        assertEquals(activo.getId(), primero.asignacion().recorrido().recorridoId().toString());
        assertEquals(List.of("p2", "p0", "p1"), primero.asignacion().palabras().stream().map(PalabraMapa::palabraId).toList());
        assertEquals(List.of("descubrir"), primero.asignacion().recorrido().etapasConfirmadas());
        assertNull(mapa.bloques().getLast().asignacion());
        assertEquals(0, mapa.completadasUnicas());
    }
    @Test void completadoYActivoSeRepresentanPorSusRecorridosReales() {
        var c = catalogo(6); var uno = normal(c.subList(0, 3), 3); var dos = normal(c.subList(3, 6), 2);
        historia(uno, dos);
        var mapa = servicio.obtener(aprendiz, version);
        assertEquals(3, mapa.completadasUnicas());
        assertTrue(mapa.primerRecorridoCompletado());
        assertEquals(List.of(EstadoBloque.COMPLETADO, EstadoBloque.EN_CURSO), mapa.bloques().stream().map(Bloque::estado).toList());
        assertEquals(uno.getId(), mapa.bloques().getFirst().asignacion().recorrido().recorridoId().toString());
        assertEquals(dos.getId(), mapa.bloques().getLast().asignacion().recorrido().recorridoId().toString());
    }
    @Test void completarTodoHabilitaRepasoPeroNoUnNodoAdicional() {
        var c = catalogo(6); historia(normal(c.subList(0, 3), 3), normal(c.subList(3, 6), 3));
        var mapa = servicio.obtener(aprendiz, version);
        assertEquals(2, mapa.bloques().size());
        assertEquals(6, mapa.completadasUnicas());
        assertTrue(mapa.repasoDisponible());
        assertNull(mapa.repasoActivo());
        assertTrue(mapa.bloques().stream().allMatch(b -> b.estado() == EstadoBloque.COMPLETADO));
    }
    @Test void repasoActivoEsSeparadoDelCaminoYConservaSuLote() {
        var c = catalogo(3); var normal = normal(c, 3); var repaso = recorrido(c, Recorrido.Tipo.REPASO, version, 1);
        historia(normal, repaso);
        var mapa = servicio.obtener(aprendiz, version);
        assertEquals(1, mapa.bloques().size());
        assertEquals(3, mapa.completadasUnicas());
        assertEquals(repaso.getId(), mapa.repasoActivo().recorrido().recorridoId().toString());
        assertEquals(normal.getId(), mapa.bloques().getFirst().asignacion().recorrido().recorridoId().toString());
    }
    @Test void repasosCompletadosNoSeConviertenEnBloquesNormales() {
        var c = catalogo(3); var r = normal(c, 3); historia(r, recorrido(c, Recorrido.Tipo.REPASO, version, 3));
        var mapa = servicio.obtener(aprendiz, version);
        assertEquals(1, mapa.bloques().size()); assertEquals(3, mapa.completadasUnicas()); assertNull(mapa.repasoActivo());
    }
    @Test void repasoSinHistoriaNormalCompletaEsConflictoNoUnaConcesionDeCobertura() {
        var c = catalogo(6); historia(normal(c.subList(0, 3), 3), recorrido(c.subList(0, 3), Recorrido.Tipo.REPASO, version, 0));
        rechaza("MAPA_INCOMPATIBLE");
    }
    @Test void versionNuevaReutilizaSoloUnTrioHistoricoCompletoSinReescribirlo() {
        var c = catalogo(6); var antiguo = recorrido(c.subList(0, 3), Recorrido.Tipo.NORMAL, "version-anterior", 3);
        historia(antiguo);
        var mapa = servicio.obtener(aprendiz, version);
        assertEquals(version, mapa.versionCatalogo());
        assertEquals("version-anterior", mapa.bloques().getFirst().asignacion().recorrido().versionCatalogo());
        assertEquals(antiguo.getId(), mapa.bloques().getFirst().asignacion().recorrido().recorridoId().toString());
        assertEquals(3, mapa.completadasUnicas());
    }
    @Test void solapamientoParcialEntreVersionesNoInventaUnBloque() {
        var c = catalogo(6); var r = normal(c.subList(0, 3), 3);
        when(palabras.findByVersionCatalogoOrderByPalabraId(version)).thenReturn(c.subList(1, 4));
        historia(r); rechaza("MAPA_INCOMPATIBLE");
    }
    @Test void historiaDeOtroCatalogoNoDesapareceNiCuentaEnElActual() {
        var c = catalogo(6); var antiguo = normal(c.subList(0, 3), 3);
        when(palabras.findByVersionCatalogoOrderByPalabraId(version)).thenReturn(c.subList(3, 6));
        historia(antiguo);
        var mapa = servicio.obtener(aprendiz, version);
        assertEquals(0, mapa.completadasUnicas());
        assertTrue(mapa.primerRecorridoCompletado());
        assertEquals(EstadoBloque.DISPONIBLE, mapa.bloques().getFirst().estado());
        verify(recorridos, never()).delete(any());
    }
    @Test void activoDeOtraVersionNoSeSustituye() {
        var c = catalogo(3); historia(recorrido(c, Recorrido.Tipo.NORMAL, "otra", 0)); rechaza("ACTIVO_INCOMPATIBLE");
    }
    @Test void historiaConPalabrasNormalesRepetidasNoSeCamuflaComoDosBloquesValidos() {
        var c = catalogo(6); historia(normal(c.subList(0, 3), 3), normal(c.subList(0, 3), 3)); rechaza("MAPA_INCOMPATIBLE");
    }
    @Test void activoNormalNoPuedeRepetirCoberturaAnterior() {
        var c = catalogo(6); historia(normal(c.subList(0, 3), 3), normal(c.subList(0, 3), 0)); rechaza("MAPA_INCOMPATIBLE");
    }
    @Test void etapasFueraDeSecuenciaNoSePublicanComoProgreso() {
        var c = catalogo(3); var r = spy(normal(c, 0));
        doReturn(List.of("menos_apoyo")).when(r).getEtapasConfirmadas(); historia(r); rechaza("MAPA_INCOMPATIBLE");
    }
    @Test void cartaIncompletaNoSePublicaComoAsignacionValida() {
        var c = catalogo(3); when(c.getFirst().contenidoCompleto()).thenReturn(false);
        historia(normal(c, 0)); rechaza("MAPA_INCOMPATIBLE");
    }
    @Test void dosActivosEnUnHistorialInvalidoNoSeReducenSilenciosamenteAUno() {
        var c = catalogo(6); historia(normal(c.subList(0, 3), 0), normal(c.subList(3, 6), 0)); rechaza("MAPA_INCOMPATIBLE");
    }
    @Test void normalSinOrdenPersistidoNoSeNumeraPorPorcentaje() {
        var c = catalogo(3); var r = spy(normal(c, 3)); historia(r);
        doReturn(null).when(r).getOrdenMapa(); rechaza("MAPA_INCOMPATIBLE");
    }
    @Test void ordenesDuplicadosOInvertidosNoSeReordenanEnMemoria() {
        var c = catalogo(6); var uno = normal(c.subList(0, 3), 3); var dos = spy(normal(c.subList(3, 6), 3));
        historia(uno, dos); doReturn(1).when(dos).getOrdenMapa(); rechaza("MAPA_INCOMPATIBLE");
    }
    @Test void cincuentaNodosSinAsignacionesSeDerivanDeUnCatalogoRealDe150() {
        catalogo(150); historia(); var mapa = servicio.obtener(aprendiz, version);
        assertEquals(50, mapa.bloques().size());
        assertEquals(50, mapa.bloques().getLast().numero());
        assertEquals(49, mapa.bloques().stream().filter(b -> b.estado() == EstadoBloque.BLOQUEADO).count());
        assertTrue(mapa.bloques().stream().allMatch(b -> b.asignacion() == null));
    }
}
