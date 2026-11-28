package com.example.espalearn.viewmodel

import androidx.lifecycle.SavedStateHandle
import com.example.espalearn.model.AvatarRef
import com.example.espalearn.model.Perfil
import com.example.espalearn.model.state.AvatarDraft
import com.example.espalearn.model.state.ModoFormularioPerfil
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

/** Reconstrucción con una copia del SavedStateHandle, no muerte real de proceso Android. */
@OptIn(ExperimentalCoroutinesApi::class)
class PerfilRestauracionTest {
    private val dispatcher = StandardTestDispatcher()
    private val hoy = LocalDate.of(2030, 6, 15)
    private val fecha = LocalDate.of(2022, 5, 10)
    private val anterior = Perfil("Deniz123", 8, AvatarRef.ArchivoPrivado("avatar_anterior.jpg"), fecha)

    @Before
    fun preparar() = Dispatchers.setMain(dispatcher)

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun copiar(handle: SavedStateHandle) = SavedStateHandle(
        handle.keys().associateWith { handle.get<Any?>(it) }
    )

    @Test
    fun `recrear creacion conserva texto fecha y candidata sin convertirlo en edicion`() {
        val handle = SavedStateHandle()
        val vm = PerfilViewModel(RepositorioFalso(), savedState = handle, hoy = { hoy })
        vm.editarNick("Borrador123")
        vm.seleccionarFecha(fecha)
        vm.capturaCorrecta("candidato_nuevo.jpg")

        val restaurado = PerfilViewModel(RepositorioFalso(), anterior, copiar(handle), hoy = { hoy })

        assertEquals(ModoFormularioPerfil.CREAR, restaurado.estado.value.modo)
        assertEquals("Borrador123", restaurado.estado.value.nick)
        assertEquals(fecha, restaurado.estado.value.fechaNacimiento)
        assertEquals(8, restaurado.estado.value.edadCalculada)
        assertEquals(AvatarDraft.ArchivoCandidato("candidato_nuevo.jpg"), restaurado.estado.value.avatarCandidato)
        assertFalse(restaurado.guardadoExitoso.value)
    }

    @Test
    fun `recrear edicion conserva avatar anterior y candidata por separado`() {
        val handle = SavedStateHandle()
        val vm = PerfilViewModel(RepositorioFalso(), anterior, handle, hoy = { hoy })
        vm.editarNick("Editado123")
        vm.capturaCorrecta("candidato_nuevo.jpg")

        val restaurado = PerfilViewModel(RepositorioFalso(), savedState = copiar(handle), hoy = { hoy })

        assertEquals(ModoFormularioPerfil.EDITAR, restaurado.estado.value.modo)
        assertEquals("Editado123", restaurado.estado.value.nick)
        assertEquals(fecha, restaurado.estado.value.fechaNacimiento)
        assertEquals(AvatarDraft.ArchivoCandidato("avatar_anterior.jpg"), restaurado.estado.value.avatarActual)
        assertEquals(AvatarDraft.ArchivoCandidato("candidato_nuevo.jpg"), restaurado.estado.value.avatarCandidato)
    }

    @Test
    fun `restaurar conserva validacion activada y permite corregir errores`() {
        val handle = SavedStateHandle()
        val vm = PerfilViewModel(RepositorioFalso(), savedState = handle, hoy = { hoy })
        vm.editarNick("ab")
        vm.guardar()

        val restaurado = PerfilViewModel(RepositorioFalso(), savedState = copiar(handle), hoy = { hoy })
        assertNotNull(restaurado.estado.value.errores.nick)
        assertNotNull(restaurado.estado.value.errores.fechaNacimiento)

        restaurado.editarNick("Deniz123")
        restaurado.seleccionarFecha(fecha)
        assertNull(restaurado.estado.value.errores.nick)
        assertNull(restaurado.estado.value.errores.fechaNacimiento)
    }

    @Test
    fun `restaurar sin haber guardado no muestra errores de campo`() {
        val handle = SavedStateHandle()
        PerfilViewModel(RepositorioFalso(), savedState = handle, hoy = { hoy }).editarNick("ab")

        val restaurado = PerfilViewModel(RepositorioFalso(), savedState = copiar(handle), hoy = { hoy })

        assertFalse(restaurado.estado.value.validacionActivada)
        assertNull(restaurado.estado.value.errores.nick)
        assertNull(restaurado.estado.value.errores.fechaNacimiento)
    }

    @Test
    fun `un borrador antiguo con solo edad no inventa fecha`() {
        val handle = SavedStateHandle(
            mapOf(
                "perfil.iniciado" to true,
                "perfil.modo" to ModoFormularioPerfil.EDITAR.name,
                "perfil.nick" to "Deniz123",
                "perfil.edad" to "8"
            )
        )

        val restaurado = PerfilViewModel(RepositorioFalso(), anterior, handle, hoy = { hoy })

        assertNull(restaurado.estado.value.fechaNacimiento)
        assertNull(restaurado.estado.value.edadCalculada)
        assertEquals("Deniz123", restaurado.estado.value.nick)
    }

    @Test
    fun `una escritura interrumpida no deja el formulario bloqueado ni anuncia exito`() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val vm = PerfilViewModel(RepositorioFalso(), anterior, handle, hoy = { hoy })
        vm.seleccionarFecha(fecha)
        vm.capturaCorrecta("candidato_nuevo.jpg")
        vm.guardar()
        assertTrue(vm.estado.value.guardando)

        val restaurado = PerfilViewModel(RepositorioFalso(), anterior, copiar(handle), hoy = { hoy })

        assertFalse(restaurado.estado.value.guardando)
        assertFalse(restaurado.guardadoExitoso.value)
        assertNotNull(restaurado.estado.value.errorGuardado)
        assertEquals(fecha, restaurado.estado.value.fechaNacimiento)
        assertEquals(AvatarDraft.ArchivoCandidato("candidato_nuevo.jpg"), restaurado.estado.value.avatarCandidato)
        advanceUntilIdle()
    }

    @Test
    fun `un formulario nuevo no hereda el borrador descartado`() {
        val vm = PerfilViewModel(RepositorioFalso(), anterior, SavedStateHandle(), hoy = { hoy })
        vm.editarNick("Descartado123")
        vm.capturaCorrecta("candidato_descartado.jpg")

        val nuevo = PerfilViewModel(RepositorioFalso(), anterior, SavedStateHandle(), hoy = { hoy })

        assertEquals(anterior.nick, nuevo.estado.value.nick)
        assertEquals(fecha, nuevo.estado.value.fechaNacimiento)
        assertNull(nuevo.estado.value.avatarCandidato)
        assertFalse(nuevo.estado.value.validacionActivada)
    }
}
