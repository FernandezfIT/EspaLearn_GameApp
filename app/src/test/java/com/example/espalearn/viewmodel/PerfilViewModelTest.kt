package com.example.espalearn.viewmodel

import com.example.espalearn.model.AvatarRef
import com.example.espalearn.model.Perfil
import com.example.espalearn.model.state.AppUiState
import com.example.espalearn.model.state.AvatarDraft
import com.example.espalearn.repository.RepositorioFalso
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    private val dispatcher = StandardTestDispatcher()

    // Reloj fijo: la fecha ficticia siempre tiene 8 años en estas pruebas.
    private val hoy = LocalDate.of(2030, 6, 15)
    private val fechaValida = LocalDate.of(2022, 5, 10)

    private val perfilExistente = Perfil(
        nick = "Deniz123",
        edad = 8,
        avatar = AvatarRef.Predeterminado,
        fechaNacimiento = fechaValida
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    @Test
    fun `no muestra errores al abrir`() {
        val vm = PerfilViewModel(RepositorioFalso(), hoy = { hoy })

        assertFalse(vm.estado.value.validacionActivada)
        assertNull(vm.estado.value.errores.nick)
        assertNull(vm.estado.value.errores.fechaNacimiento)
    }

    @Test
    fun `guardar invalido activa los errores por campo`() {
        val vm = PerfilViewModel(RepositorioFalso(), hoy = { hoy })
        vm.editarNick("ab")

        vm.guardar()

        assertNotNull(vm.estado.value.errores.nick)
        assertNotNull(vm.estado.value.errores.fechaNacimiento)
        assertFalse(vm.estado.value.guardando)
    }

    @Test
    fun `corregir despues de guardar actualiza los errores`() {
        val vm = PerfilViewModel(RepositorioFalso(), hoy = { hoy })
        vm.editarNick("ab")
        vm.guardar()
        assertNotNull(vm.estado.value.errores.nick)
        assertNotNull(vm.estado.value.errores.fechaNacimiento)

        vm.editarNick("Deniz")
        vm.seleccionarFecha(fechaValida)

        assertNull(vm.estado.value.errores.nick)
        assertNull(vm.estado.value.errores.fechaNacimiento)
    }

    @Test
    fun `guardar valido confirma y no bloquea la salida`() = runTest(dispatcher) {
        val vm = PerfilViewModel(RepositorioFalso(), hoy = { hoy })
        vm.editarNick("Deniz123")
        vm.seleccionarFecha(fechaValida)

        vm.guardar()
        assertTrue(vm.estado.value.guardando)

        advanceUntilIdle()

        assertFalse(vm.estado.value.guardando)
        assertTrue(vm.guardadoExitoso.value)
        assertNull(vm.estado.value.errorGuardado)
    }

    @Test
    fun `fallo de guardado conserva el borrador y permite reintentar`() = runTest(dispatcher) {
        val repositorio = RepositorioFalso()
        repositorio.falloEscritura = true
        val vm = PerfilViewModel(repositorio, hoy = { hoy })
        vm.editarNick("Deniz123")
        vm.seleccionarFecha(fechaValida)

        vm.guardar()
        advanceUntilIdle()

        assertNotNull(vm.estado.value.errorGuardado)
        assertFalse(vm.guardadoExitoso.value)
        // El borrador permanece para corregir o reintentar.
        assertEquals("Deniz123", vm.estado.value.nick)
        assertEquals(fechaValida, vm.estado.value.fechaNacimiento)
    }

    @Test
    fun `modo editar precarga el perfil existente con su fecha y edad calculada`() {
        val vm = PerfilViewModel(RepositorioFalso(), perfilExistente, hoy = { hoy })

        assertEquals("Deniz123", vm.estado.value.nick)
        assertEquals(fechaValida, vm.estado.value.fechaNacimiento)
        assertEquals(8, vm.estado.value.edadCalculada)
    }

    @Test
    fun `perfil legado sin fecha se abre sin inventar una fecha`() {
        val legado = perfilExistente.copy(fechaNacimiento = null)
        val vm = PerfilViewModel(RepositorioFalso(), legado, hoy = { hoy })

        assertNull(vm.estado.value.fechaNacimiento)
        assertNull(vm.estado.value.edadCalculada)
        assertEquals("Deniz123", vm.estado.value.nick)
    }

    @Test
    fun `perfil legado no puede guardar sin elegir una fecha`() {
        val legado = perfilExistente.copy(fechaNacimiento = null)
        val vm = PerfilViewModel(RepositorioFalso(), legado, hoy = { hoy })

        vm.guardar()

        assertNotNull(vm.estado.value.errores.fechaNacimiento)
        assertFalse(vm.guardadoExitoso.value)
    }

    @Test
    fun `la candidata solo se persiste al guardar un perfil valido`() = runTest(dispatcher) {
        val repositorio = RepositorioFalso()
        val vm = PerfilViewModel(repositorio, hoy = { hoy })
        vm.capturaCorrecta("candidato_nuevo.jpg")

        // Sin fecha ni nick válido no se persiste nada.
        vm.guardar()
        advanceUntilIdle()
        assertEquals(AppUiState.ListoSinPerfil, repositorio.estadoAplicacion.value)

        vm.editarNick("Deniz123")
        vm.seleccionarFecha(fechaValida)
        vm.guardar()
        advanceUntilIdle()

        val guardado = repositorio.estadoAplicacion.value as AppUiState.ListoConPerfil
        assertEquals(AvatarRef.ArchivoPrivado("candidato_nuevo.jpg"), guardado.perfil.avatar)
        assertEquals(fechaValida, guardado.perfil.fechaNacimiento)
        assertTrue(vm.guardadoExitoso.value)
    }

    @Test
    fun `cancelar o fallar otro intento conserva la candidata anterior`() {
        val vm = PerfilViewModel(RepositorioFalso(), perfilExistente, hoy = { hoy })
        vm.capturaCorrecta("candidato_primero.jpg")

        vm.capturaCancelada()
        assertEquals(AvatarDraft.ArchivoCandidato("candidato_primero.jpg"), vm.estado.value.avatarCandidato)
        assertNull(vm.estado.value.errorCaptura)

        vm.capturaFallida("Cámara no disponible")
        assertEquals(AvatarDraft.ArchivoCandidato("candidato_primero.jpg"), vm.estado.value.avatarCandidato)
        assertNotNull(vm.estado.value.errorCaptura)
    }

    @Test
    fun `fallo al guardar candidata conserva avatar persistido y permite reintentar`() = runTest(dispatcher) {
        val repositorio = RepositorioFalso()
        val anterior = perfilExistente.copy(avatar = AvatarRef.ArchivoPrivado("avatar_anterior.jpg"))
        repositorio.guardarPerfil(anterior)
        val vm = PerfilViewModel(repositorio, anterior, hoy = { hoy })
        vm.capturaCorrecta("candidato_nuevo.jpg")
        repositorio.falloEscritura = true

        vm.guardar()
        advanceUntilIdle()
        val sinCambios = repositorio.estadoAplicacion.value as AppUiState.ListoConPerfil
        assertEquals(anterior.avatar, sinCambios.perfil.avatar)
        assertEquals(fechaValida, sinCambios.perfil.fechaNacimiento)
        assertEquals(AvatarDraft.ArchivoCandidato("candidato_nuevo.jpg"), vm.estado.value.avatarCandidato)
        assertFalse(vm.guardadoExitoso.value)

        repositorio.falloEscritura = false
        vm.guardar()
        advanceUntilIdle()
        val actualizado = repositorio.estadoAplicacion.value as AppUiState.ListoConPerfil
        assertEquals(AvatarRef.ArchivoPrivado("candidato_nuevo.jpg"), actualizado.perfil.avatar)
        assertEquals(fechaValida, actualizado.perfil.fechaNacimiento)
        assertTrue(vm.guardadoExitoso.value)
    }

    @Test
    fun `captura cancelada no es error`() {
        val vm = PerfilViewModel(RepositorioFalso(), hoy = { hoy })

        vm.capturaFallida("No se pudo abrir la cámara")
        assertNotNull(vm.estado.value.errorCaptura)

        vm.capturaCancelada()
        assertNull(vm.estado.value.errorCaptura)
    }
}
