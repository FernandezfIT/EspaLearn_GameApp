package com.example.espalearn

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.espalearn.model.AvatarRef
import com.example.espalearn.model.Etapa
import com.example.espalearn.model.Perfil
import com.example.espalearn.repository.AppPreferencesStore
import com.example.espalearn.repository.LocalAppRepository
import com.example.espalearn.repository.Resultado
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.UUID

/**
 * Comprobación real y aislada de DataStore (archivo temporal en caché de la
 * app de pruebas), no un fake que ya devuelve un perfil nuevo. No usa el
 * DataStore del dispositivo ni datos de una persona real.
 */
@RunWith(AndroidJUnit4::class)
class PreferenciasFechaNacimientoTest {

    private lateinit var archivo: File
    private lateinit var scope: CoroutineScope
    private lateinit var store: DataStore<Preferences>

    @Before
    fun preparar() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        archivo = File(contexto.cacheDir, "fecha_${UUID.randomUUID()}.preferences_pb")
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        store = PreferenceDataStoreFactory.create(scope = scope, produceFile = { archivo })
    }

    @After
    fun limpiar() {
        scope.cancel()
        archivo.delete()
    }

    @Test
    fun `perfil del esquema 1 sin fecha sigue siendo valido`() = runBlocking {
        store.edit { prefs ->
            prefs[intPreferencesKey("version_esquema")] = 1
            prefs[stringPreferencesKey("perfil_nick")] = "Legado123"
            prefs[intPreferencesKey("perfil_edad")] = 8
            prefs[stringPreferencesKey("avatar_tipo")] = "predeterminado"
            prefs[stringPreferencesKey("etapas_completadas")] = ""
            prefs[stringPreferencesKey("etapa_activa")] = Etapa.DESCUBRIR.id
            prefs[booleanPreferencesKey("marco_aplicado")] = false
        }

        val instantanea = AppPreferencesStore(store).leer()

        assertNotNull(instantanea.perfil)
        assertNull(instantanea.perfil?.fechaNacimiento)
        assertEquals("Legado123", instantanea.perfil?.nick)
        assertEquals(8, instantanea.perfil?.edad)
    }

    @Test
    fun `guardar fecha la persiste y un avatar posterior no la borra`() = runBlocking {
        val fecha = LocalDate.of(2022, 5, 10)
        val repositorio = LocalAppRepository(AppPreferencesStore(store))
        val perfil = Perfil("Deniz123", 8, AvatarRef.Predeterminado, fecha)

        assertTrue(repositorio.guardarPerfil(perfil) is Resultado.Exito)
        assertEquals(fecha, AppPreferencesStore(store).leer().perfil?.fechaNacimiento)

        repositorio.recargar()
        assertTrue(repositorio.confirmarAvatar(AvatarRef.ArchivoPrivado("avatar.jpg")) is Resultado.Exito)

        val segunda = AppPreferencesStore(store).leer()
        assertEquals(fecha, segunda.perfil?.fechaNacimiento)
        assertEquals(AvatarRef.ArchivoPrivado("avatar.jpg"), segunda.perfil?.avatar)
    }

    @Test
    fun `fecha malformada es error de lectura recuperable`() = runBlocking {
        store.edit { prefs ->
            prefs[intPreferencesKey("version_esquema")] = 2
            prefs[stringPreferencesKey("perfil_nick")] = "Deniz123"
            prefs[intPreferencesKey("perfil_edad")] = 8
            prefs[stringPreferencesKey("avatar_tipo")] = "predeterminado"
            prefs[stringPreferencesKey("perfil_fecha_nacimiento")] = "2022-13-40"
        }

        try {
            AppPreferencesStore(store).leer()
            throw AssertionError("Se esperaba un error de lectura recuperable")
        } catch (_: IOException) {
            // El repositorio lo convierte en ErrorLectura sin borrar el perfil.
        }
    }
}
