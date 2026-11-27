package com.example.espalearn

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.navigation.compose.rememberNavController
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.espalearn.app.AppContainer
import com.example.espalearn.data.local.ContenidoDatabase
import com.example.espalearn.data.remote.*
import com.example.espalearn.domain.ev3.*
import com.example.espalearn.model.*
import com.example.espalearn.navigation.AppNavHost
import com.example.espalearn.platform.PermisoRedLocal
import com.example.espalearn.ui.theme.EspaLearn_turco_espaniolTheme
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/** Cambio real 3→60(descartado)→150; guarda perfil/cache/historia/feedback. Sólo pruebas. */
@RunWith(AndroidJUnit4::class)
class CatalogoCompletoRealTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    @Test fun integra150ConDescarteExternoSinPerderResumenCacheNiPerfil() {
        val args = InstrumentationRegistry.getArguments()
        Assume.assumeTrue(args.getString("runBackendTests") == "true")
        val inst = InstrumentationRegistry.getInstrumentation()
        val contexto = inst.targetContext
        if (PermisoRedLocal.requerido(contexto)) inst.uiAutomation.grantRuntimePermission(contexto.packageName, PermisoRedLocal.NOMBRE)
        val sufijo = UUID.randomUUID().toString()
        val archivo = File(contexto.cacheDir, "provisional_$sufijo.preferences_pb")
        val nombreDb = "provisional_$sufijo.db"
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(scope = scope) { archivo }
        val db = Room.databaseBuilder(contexto, ContenidoDatabase::class.java, nombreDb).build()
        val api = RecorridosApi.crear(args.getString("backendTestUrl") ?: BuildConfig.API_BASE_URL)
        val posts = AtomicInteger()
        val contada = object : RecorridosApi by api {
            override suspend fun crear(aprendiz: String, entrada: InicioDto): RecorridoDto {
                posts.incrementAndGet(); return api.crear(aprendiz, entrada)
            }
        }
        try {
            val antiguo = AppContainer(contexto, store, db, api, "prueba-3-v1")
            val nuevo = AppContainer(contexto, store, db, contada) // Predeterminado150 de la app.
            val previos = runBlocking {
                antiguo.repositorio.recargar()
                antiguo.repositorio.guardarPerfil(Perfil("Catalogo150", 8, AvatarRef.Predeterminado))
                suspend fun completar(tipo: TipoRecorrido): String {
                    var id = ""
                    repeat(3) {
                        val p = antiguo.vertical.preparar(tipo); id = p.recorrido.recorridoId
                        antiguo.vertical.confirmar(p, p.unidades.map { u -> ResultadoPalabra(u.id,
                            if (p.etapa == Etapa.DESCUBRIR) null else u.opciones.first().id, false) })
                        antiguo.vertical.solicitarFeedback(id, p.etapa) // Proveedor apagado, alternativa persistida.
                    }
                    return id
                }
                val normal = completar(TipoRecorrido.NORMAL)
                completar(TipoRecorrido.REPASO)
                val frase = antiguo.vertical.consultarFeedback(normal, Etapa.MENOS_APOYO)
                val intermedio = AppContainer(contexto, store, db, api, "provisional-60-v1")
                val descartable = intermedio.vertical.preparar()
                intermedio.vertical.confirmar(descartable, descartable.unidades.map { ResultadoPalabra(it.id, null, false) })
                intermedio.vertical.descartar(descartable.recorrido.recorridoId)
                com.example.espalearn.data.local.PreferenciasEv3(store).recordarRecorrido(descartable.recorrido.recorridoId)
                antiguo.vertical.aplicarMarco(true)
                val info = antiguo.vertical.preferencias()
                val estado = nuevo.vertical.cargar()
                assertEquals("catalogo-150-v1", estado.mapa!!.versionCatalogo)
                assertEquals(50, estado.mapa!!.bloques.size)
                assertEquals(3, estado.progreso.completadasUnicas)
                assertEquals(150, estado.progreso.totalPalabras)
                assertEquals(normal, estado.mapa!!.bloques.first().asignacion!!.recorrido.recorridoId)
                assertEquals(normal, estado.recorrido!!.recorridoId)
                assertNull(nuevo.vertical.preferencias().ultimoRecorridoId)
                assertEquals(frase, nuevo.vertical.consultarFeedback(normal, Etapa.MENOS_APOYO))
                assertTrue(nuevo.vertical.preferencias().marcoAplicado)
                assertEquals(info.aprendizId, nuevo.vertical.preferencias().aprendizId)
                nuevo.repositorio.recargar()
                Triple(info.aprendizId, normal, descartable.recorrido.palabraIds)
            }
            ui.setContent {
                EspaLearn_turco_espaniolTheme {
                    Scaffold(Modifier.fillMaxSize()) { margenes ->
                        AppNavHost(nuevo, rememberNavController(), Modifier.padding(margenes))
                    }
                }
            }
            fun esperar(tag: String) { ui.waitUntil(30_000) {
                ui.onAllNodesWithTag(tag).filter(isEnabled()).fetchSemanticsNodes().size == 1
            } }
            esperar("ev3_abrir")
            ui.onNodeWithTag("ev3_catalogo_demo").assertIsDisplayed()
            ui.onNodeWithTag("ev3_cobertura").assertTextEquals("Palabras recorridas: 3 de 150")
            File(contexto.cacheDir, "catalogo150-mapa.png").outputStream().use {
                requireNotNull(inst.uiAutomation.takeScreenshot()).compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            ui.onNodeWithTag("ev3_opciones").performClick()
            ui.onNodeWithText("Ver resumen").assertExists()
            ui.onNodeWithText("Cerrar").performClick()
            ui.onNodeWithTag("ev3_mapa").performScrollToNode(hasTestTag("ev3_nodo_1"))
            ui.onNodeWithTag("ev3_nodo_1").performClick()
            ui.onNodeWithTag("ev3_palabras_bloque").assertExists()
            ui.onNodeWithTag("ev3_ficha_cerrar").performScrollTo().performClick()
            assertEquals(0, posts.get()) // Consultar historia no inicia el bloque siguiente.
            esperar("ev3_abrir"); ui.onNodeWithTag("ev3_abrir").performClick()
            for (paso in 1..3) {
                ui.waitUntil(30_000) { ui.onAllNodesWithText("Paso $paso de 3").fetchSemanticsNodes().isNotEmpty() }
                esperar("sesion_continuar"); ui.onNodeWithTag("sesion_continuar").performClick()
            }
            esperar("ev3_cierre_continuar"); ui.onNodeWithTag("ev3_cierre_continuar").performClick()
            esperar("ev3_abrir")
            runBlocking {
                val estado = nuevo.vertical.cargar()
                val r = requireNotNull(estado.mapa!!.activo).recorrido
                assertEquals("catalogo-150-v1", r.versionCatalogo)
                assertTrue(r.palabraIds.none { it in setOf("pan", "manzana", "pera") })
                assertEquals(Etapa.CON_APOYO, r.etapaPendiente)
                assertEquals(r.recorridoId, nuevo.vertical.preparar().recorrido.recorridoId)
                assertEquals(previos.second, estado.mapa!!.bloques.first().asignacion!!.recorrido.recorridoId)
                withContext(Dispatchers.IO) {
                    assertEquals(3, db.contenidoDao().leer("prueba-3-v1", listOf("pan", "manzana", "pera")).size)
                    assertEquals(3, db.contenidoDao().leer("catalogo-150-v1", r.palabraIds).size)
                    assertEquals(3, db.contenidoDao().leer("provisional-60-v1", previos.third).size)
                }
                assertEquals(previos.first, nuevo.vertical.preferencias().aprendizId)
            }
            assertEquals(1, posts.get())
        } finally {
            ui.activityRule.scenario.close(); db.close(); scope.cancel()
            contexto.deleteDatabase(nombreDb); archivo.delete()
        }
    }
}
