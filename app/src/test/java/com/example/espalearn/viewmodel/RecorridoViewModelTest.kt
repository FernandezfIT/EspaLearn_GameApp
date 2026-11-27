package com.example.espalearn.viewmodel

import com.example.espalearn.domain.ev3.*
import com.example.espalearn.model.*
import com.example.espalearn.repository.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.*
import org.junit.Assert.*
import java.io.IOException
import java.util.UUID

/** Función: verificar estados MVVM de carga/preparación/error sin fingir integración de red. */
@OptIn(ExperimentalCoroutinesApi::class)
class RecorridoViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @Before fun preparar() = Dispatchers.setMain(dispatcher)
    @After fun limpiar() = Dispatchers.resetMain()

    // Carga: conservar preferencias locales aunque el servidor no sea alcanzable.
    @Test fun `error de lectura remota no significa ausencia ni borra marco`() = runTest(dispatcher) {
        val repo = VerticalPrueba().apply { falloCarga = true }
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        assertNotNull(vm.estado.value.error)
        assertNull(vm.estado.value.remoto)
        assertTrue(vm.estado.value.marcoAplicado)
        assertFalse(vm.estado.value.cargando)
        assertFalse(vm.estado.value.operando)
    }
    @Test fun `preparacion fallida no solicita navegacion`() = runTest(dispatcher) {
        val repo = VerticalPrueba().apply { falloPreparacion = true }
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        var navegaciones = 0
        vm.abrir { navegaciones++ }; advanceUntilIdle()
        assertEquals(0, navegaciones)
        assertNull(vm.estado.value.preparada)
        assertNotNull(vm.estado.value.error)
        assertFalse(vm.estado.value.operando)
    }
    @Test fun `preparacion exitosa habilita una sesion del recorrido real`() = runTest(dispatcher) {
        val repo = VerticalPrueba()
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        var navegaciones = 0
        vm.abrir { navegaciones++ }; advanceUntilIdle()
        assertEquals(1, navegaciones)
        assertEquals(repo.recorrido.recorridoId, vm.estado.value.preparada?.recorrido?.recorridoId)
        assertEquals(3, vm.estado.value.preparada?.unidades?.size)
    }
    @Test fun `fallo al cerrar no cambia etapas confirmadas`() = runTest(dispatcher) {
        val repo = VerticalPrueba()
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        val preparada = repo.preparar()
        val resultado = vm.confirmar(preparada, preparada.unidades.map { ResultadoPalabra(it.id, null, false) })
        assertTrue(resultado is Resultado.Fallo)
        assertTrue(vm.estado.value.remoto?.recorrido?.etapasConfirmadas.orEmpty().isEmpty())
    }

    @Test fun `Inicio conserva el recorrido mientras el descarte esta sin confirmar`() = runTest(dispatcher) {
        val pendiente = CompletableDeferred<DescarteRecorrido>()
        val repo = VerticalPrueba().apply { descarte = { pendiente.await() } }
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        vm.descartar(repo.recorrido.recorridoId); runCurrent()
        assertTrue(vm.estado.value.operando)
        assertEquals(repo.recorrido, vm.estado.value.remoto?.recorrido)
        vm.descartar(repo.recorrido.recorridoId)
        assertEquals(1, repo.descartes)
        pendiente.completeExceptionally(FalloOperacionEv3("No se pudo verificar el descarte."))
        advanceUntilIdle()
        assertEquals(repo.recorrido, vm.estado.value.remoto?.recorrido)
        assertEquals("No se pudo verificar el descarte.", vm.estado.value.error)
        assertFalse(vm.estado.value.operando)
    }

    @Test fun `una confirmacion para otro ID no descarta el activo nuevo`() = runTest(dispatcher) {
        val repo = VerticalPrueba()
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        vm.descartar(UUID.randomUUID().toString()); advanceUntilIdle()
        assertEquals(0, repo.descartes)
        assertEquals(repo.recorrido, vm.estado.value.remoto?.recorrido)
    }

    @Test fun `el descarte verificado quita el activo y conserva datos del aprendiz`() = runTest(dispatcher) {
        val repo = VerticalPrueba().apply {
            descarte = { disponible = false; DescarteRecorrido.AusenciaConfirmada }
        }
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        vm.abrir { }; advanceUntilIdle()
        vm.descartar(repo.recorrido.recorridoId); advanceUntilIdle()
        assertNull(vm.estado.value.remoto?.recorrido)
        assertNull(vm.estado.value.preparada)
        assertEquals("identidad-prueba", vm.estado.value.info?.aprendizId)
        assertTrue(vm.estado.value.marcoAplicado)
        assertEquals(1, repo.descartes)
    }

    @Test fun `repaso no se abre antes de agotar el catalogo ni sustituye un activo`() = runTest(dispatcher) {
        val repo = VerticalPrueba()
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        vm.abrir(TipoRecorrido.REPASO) { fail("No debe navegar con un normal activo") }; advanceUntilIdle()
        assertTrue(repo.tiposPreparados.isEmpty())
        repo.disponible = false
        vm.recargar(); advanceUntilIdle()
        vm.abrir(TipoRecorrido.REPASO) { fail("No debe navegar antes de cubrir el catálogo") }; advanceUntilIdle()
        assertTrue(repo.tiposPreparados.isEmpty())
    }

    @Test fun `repaso requiere accion explicita y conserva marco y cobertura`() = runTest(dispatcher) {
        val repo = VerticalPrueba().apply { disponible = false; progreso = ProgresoEv3(3, 3, true) }
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        assertTrue(repo.tiposPreparados.isEmpty())
        var navegaciones = 0
        vm.abrir(TipoRecorrido.REPASO) { navegaciones++ }
        vm.abrir(TipoRecorrido.REPASO) { navegaciones++ }
        advanceUntilIdle()
        assertEquals(1, navegaciones)
        assertEquals(listOf(TipoRecorrido.REPASO), repo.tiposPreparados)
        assertEquals(TipoRecorrido.REPASO, vm.estado.value.preparada?.recorrido?.tipo)
        assertEquals(ProgresoEv3(3, 3, true), vm.estado.value.remoto?.progreso)
        assertTrue(vm.estado.value.marcoAplicado)
    }

    @Test fun `actualizacion fallida conserva mapa anterior sin permitir iniciar`() = runTest(dispatcher) {
        val repo = VerticalPrueba().apply { mapa = MapaRecorridos("v1", ProgresoEv3(0, 3, false),
            listOf(BloqueMapa(1, EstadoBloqueMapa.DISPONIBLE, null)), null) }
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        val anterior = vm.estado.value.remoto?.mapa
        repo.falloCarga = true
        vm.recargar(); advanceUntilIdle()
        assertSame(anterior, vm.estado.value.remoto?.mapa)
        assertNotNull(vm.estado.value.error)
        vm.abrir { fail("Error de lectura no habilita comenzar") }; advanceUntilIdle()
        assertTrue(repo.tiposPreparados.isEmpty())
    }

    @Test fun `retomar repaso usa el tipo del activo del mapa sin pedir otro normal`() = runTest(dispatcher) {
        val repo = VerticalPrueba()
        fun asignacion(r: RecorridoEv3) = AsignacionMapa(r, r.palabraIds.map { PalabraMapa(it, it, "imagen") })
        val completado = repo.recorrido.copy(estado = EstadoRecorrido.COMPLETADO, etapasConfirmadas = Etapa.entries)
        val repaso = repo.recorrido.copy(recorridoId = UUID.randomUUID().toString(), tipo = TipoRecorrido.REPASO)
        repo.mapa = MapaRecorridos("v1", ProgresoEv3(3, 3, true), listOf(BloqueMapa(1, EstadoBloqueMapa.COMPLETADO, asignacion(completado))), asignacion(repaso))
        repo.progreso = ProgresoEv3(3, 3, true)
        val vm = RecorridoViewModel(repo)
        vm.recargar(); advanceUntilIdle()
        vm.abrir { }; advanceUntilIdle()
        assertEquals(listOf(TipoRecorrido.REPASO), repo.tiposPreparados)
    }

    // Doble explícito: no implementa SQL, HTTP ni una caché real.
    private class VerticalPrueba : VerticalRepository {
        val recorrido = RecorridoEv3(UUID.randomUUID().toString(), "v1", TipoRecorrido.NORMAL,
            EstadoRecorrido.ACTIVO, listOf("a", "b", "c"), emptyList())
        var falloCarga = false; var falloPreparacion = false
        var disponible = true
        var progreso = ProgresoEv3(0, 3, false)
        var mapa: MapaRecorridos? = null
        val tiposPreparados = mutableListOf<TipoRecorrido>()
        var descartes = 0
        var descarte: suspend () -> DescarteRecorrido = { error("No usado") }
        override suspend fun preferencias() = PreferenciasUsuarioEv3("identidad-prueba", null, true, true)
        override suspend fun cargar(): EstadoVertical {
            if (falloCarga) throw IOException("Fallo sintético")
            return EstadoVertical(recorrido.takeIf { disponible }, progreso, mapa)
        }
        override suspend fun preparar(tipo: TipoRecorrido): SesionPreparada {
            tiposPreparados.add(tipo)
            if (falloPreparacion) throw IOException("Fallo sintético")
            val unidades = recorrido.palabraIds.map { id -> Unidad(id, TemaUnidad.ALIMENTOS, id, "apoyo", "imagen",
                listOf(OpcionUnidad("a", "A"), OpcionUnidad("b", "B")), "a") }
            return SesionPreparada(recorrido.copy(tipo = tipo), Etapa.DESCUBRIR, unidades)
        }
        override suspend fun confirmar(preparada: SesionPreparada, resultados: List<ResultadoPalabra>): RecorridoEv3 = throw IOException("Fallo sintético")
        override suspend fun descartar(recorridoId: String): DescarteRecorrido { descartes++; return descarte() }
        override suspend fun solicitarFeedback(recorridoId: String, etapa: Etapa): FraseFeedbackEv3 = error("No usado")
        override suspend fun consultarFeedback(recorridoId: String, etapa: Etapa): FraseFeedbackEv3 = error("No usado")
        override suspend fun aplicarMarco(aplicado: Boolean) { }
    }
}
