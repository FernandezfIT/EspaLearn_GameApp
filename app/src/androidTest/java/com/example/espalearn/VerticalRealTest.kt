package com.example.espalearn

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
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.espalearn.app.AppContainer
import com.example.espalearn.data.local.ContenidoDatabase
import com.example.espalearn.data.remote.*
import com.example.espalearn.domain.ev3.EstadoRecorrido
import com.example.espalearn.domain.ev3.TipoRecorrido
import com.example.espalearn.model.*
import com.example.espalearn.navigation.AppNavHost
import com.example.espalearn.platform.PermisoRedLocal
import com.example.espalearn.repository.Resultado
import com.example.espalearn.ui.theme.EspaLearn_turco_espaniolTheme
import kotlinx.coroutines.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
import java.net.SocketTimeoutException
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

/** Función: recorrer la UI real con Retrofit, Room y Spring/MySQL; opt-in requiere servidor de demo. */
@RunWith(AndroidJUnit4::class)
class VerticalRealTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private var db: ContenidoDatabase? = null
    private var scope: CoroutineScope? = null
    private var nombre: String? = null
    private var archivo: File? = null

    // Aislamiento: nombre/identidad/almacenes propios; nunca limpiar datos del perfil del usuario.
    @After fun limpiar() {
        ui.activityRule.scenario.close()
        db?.close(); scope?.cancel()
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        nombre?.let { contexto.deleteDatabase(it) }
        archivo?.delete()
    }
    private fun esperarTag(tag: String) {
        // Esperar habilitación Y visibilidad: el feedback remoto puede insertar contenido en Resumen.
        // Sólo se desplaza una lectura de layout; nunca se reitera un clic ni una mutación HTTP.
        ui.waitUntil(30_000) {
            if (ui.onAllNodesWithTag(tag).filter(isEnabled()).fetchSemanticsNodes().size != 1) false
            else {
                val nodo = ui.onNodeWithTag(tag)
                if (!nodo.isDisplayed() && ui.onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction()))
                        .fetchSemanticsNodes().isNotEmpty()) nodo.performScrollTo()
                nodo.isDisplayed()
            }
        }
    }

    private fun iniciarAppAislada(version: String = "prueba-3-v1", conApi: (RecorridosApi) -> RecorridosApi = { it }): AppContainer {
        val args = InstrumentationRegistry.getArguments()
        Assume.assumeTrue("Requiere backend real y argumento runBackendTests=true", args.getString("runBackendTests") == "true")
        val instrumentacion = InstrumentationRegistry.getInstrumentation()
        val contexto = instrumentacion.targetContext
        if (PermisoRedLocal.requerido(contexto)) instrumentacion.uiAutomation.grantRuntimePermission(contexto.packageName, PermisoRedLocal.NOMBRE)
        val sufijo = UUID.randomUUID().toString()
        nombre = "vertical_real_$sufijo.db"
        db = Room.databaseBuilder(contexto, ContenidoDatabase::class.java, requireNotNull(nombre)).build()
        archivo = File(contexto.cacheDir, "vertical_$sufijo.preferences_pb")
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val store = PreferenceDataStoreFactory.create(scope = requireNotNull(scope)) { requireNotNull(archivo) }
        val api = RecorridosApi.crear(args.getString("backendTestUrl") ?: BuildConfig.API_BASE_URL)
        val container = AppContainer(contexto, store, db, conApi(api), version)
        runBlocking {
            container.repositorio.recargar()
            assertTrue(container.repositorio.guardarPerfil(Perfil("PruebaF2", 8, AvatarRef.Predeterminado)) is Resultado.Exito)
        }
        // Flujo auténtico: mismos NavHost/ViewModels/repositorios que producción, sin API simulada.
        ui.setContent {
            EspaLearn_turco_espaniolTheme {
                Scaffold(Modifier.fillMaxSize()) { margenes ->
                    AppNavHost(container, rememberNavController(), Modifier.padding(margenes))
                }
            }
        }
        return container
    }

    @Test fun tresEtapasDesdePantallasConfirmanTresPalabrasEnServidor() {
        val container = iniciarAppAislada()
        for (etapa in 0..2) {
            esperarTag("ev3_abrir")
            ui.onNodeWithTag("ev3_abrir").assertIsEnabled().performClick()
            for (paso in 1..3) {
                ui.waitUntil(30_000) { ui.onAllNodesWithText("Paso $paso de 3").fetchSemanticsNodes().isNotEmpty() }
                if (etapa > 0) {
                    esperarTag("opcion_0")
                    ui.onNodeWithTag("opcion_0").performClick() // Puede ser incorrecta: no hay nota mínima.
                }
                esperarTag("sesion_continuar")
                ui.onNodeWithTag("sesion_continuar").performClick()
            }
            esperarTag("ev3_cierre_continuar")
            ui.onNodeWithTag("ev3_feedback_cierre").assertExists()
            ui.onNodeWithTag("ev3_cierre_continuar").assertIsEnabled().performClick()
        }
        // Comprobación independiente de UI: consultar el resultado remoto y la caché SQL usada.
        ui.waitUntil(30_000) { ui.onAllNodesWithText("Recorrido completado").fetchSemanticsNodes().isNotEmpty() }
        ui.waitUntil(30_000) { ui.onAllNodesWithText("Palabras recorridas: 3 de 3").fetchSemanticsNodes().isNotEmpty() }
        esperarTag("ev3_feedback_cierre")
        ui.onNodeWithTag("ev3_descartar").assertDoesNotExist()
        runBlocking {
            val remoto = container.vertical.cargar()
            assertEquals(EstadoRecorrido.COMPLETADO, remoto.recorrido?.estado)
            assertEquals(3, remoto.progreso.completadasUnicas)
            assertTrue(remoto.progreso.primerRecorridoCompletado)
            val ids = requireNotNull(remoto.recorrido).palabraIds
            withContext(Dispatchers.IO) { assertEquals(3, requireNotNull(db).contenidoDao().leer("prueba-3-v1", ids).size) }
            val perfil = container.repositorio.estadoAplicacion.value as com.example.espalearn.model.state.AppUiState.ListoConPerfil
            assertTrue(perfil.progreso.etapasCompletadas.isEmpty())
        }
    }

    private fun recorrerEtapa(etapa: Int, repaso: Boolean = false) {
        for (paso in 1..3) {
            try {
                ui.waitUntil(30_000) { ui.onAllNodesWithText("Paso $paso de 3").fetchSemanticsNodes().isNotEmpty() }
            } catch (error: androidx.compose.ui.test.ComposeTimeoutException) {
                val pantalla = runCatching { ui.onRoot(useUnmergedTree = true).printToString() }.getOrElse { it.toString() }
                throw AssertionError("No apareció el paso $paso. Estado de pantalla:\n$pantalla", error)
            }
            if (repaso) ui.onNodeWithText("Repaso · ${listOf("Descubrir", "Con apoyo", "Menos apoyo")[etapa]}").assertExists()
            if (etapa > 0) {
                esperarTag("opcion_0")
                ui.onNodeWithTag("opcion_0").performClick()
            }
            esperarTag("sesion_continuar")
            ui.onNodeWithTag("sesion_continuar").performClick()
        }
        esperarTag("ev3_cierre_continuar")
        ui.onNodeWithTag("ev3_cierre_continuar").performClick()
    }

    @Test fun repasoVoluntarioSeRetomaCompletaYDescartaSinInflarCobertura() {
        val container = iniciarAppAislada()
        ui.onNodeWithTag("ev3_repasar").assertDoesNotExist()
        for (etapa in 0..2) {
            esperarTag("ev3_abrir")
            ui.onNodeWithTag("ev3_abrir").performClick()
            recorrerEtapa(etapa)
        }
        esperarTag("ev3_repasar")
        val anterior = runBlocking { container.vertical.cargar() }
        val normal = requireNotNull(anterior.recorrido)
        val info = runBlocking { container.vertical.preferencias() }
        assertEquals(TipoRecorrido.NORMAL, normal.tipo)
        ui.onNodeWithTag("ev3_abrir").assertDoesNotExist()
        // La consulta/recomposición al agotar el catálogo no abre un repaso por sí sola.
        assertEquals(normal.recorridoId, runBlocking { container.vertical.cargar().recorrido?.recorridoId })
        // El GET de feedback puede insertar contenido sobre el botón mientras hacemos consultas externas.
        esperarTag("ev3_repasar")
        ui.onNodeWithTag("ev3_repasar").performClick()
        recorrerEtapa(0, repaso = true)
        esperarTag("ev3_abrir")
        ui.onNodeWithText("Retomar repaso").assertExists()
        val activo = runBlocking { requireNotNull(container.vertical.cargar().recorrido) }
        assertEquals(TipoRecorrido.REPASO, activo.tipo)
        assertNotEquals(normal.recorridoId, activo.recorridoId)
        assertEquals(normal.palabraIds.toSet(), activo.palabraIds.toSet())
        ui.onNodeWithTag("ev3_repasar").assertDoesNotExist()
        ui.onNodeWithTag("ev3_abrir").performClick()
        esperarTag("opcion_0")
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        esperarTag("ev3_abrir")
        assertEquals(activo, runBlocking { container.vertical.cargar().recorrido })
        for (etapa in 1..2) {
            esperarTag("ev3_abrir")
            ui.onNodeWithTag("ev3_abrir").performClick()
            recorrerEtapa(etapa, repaso = true)
        }
        esperarTag("ev3_repasar")
        ui.onNodeWithText("Repaso completado").assertExists()
        ui.onNodeWithTag("ev3_descartar").assertDoesNotExist()
        val completado = runBlocking { container.vertical.cargar() }
        assertEquals(EstadoRecorrido.COMPLETADO, completado.recorrido?.estado)
        assertEquals(anterior.progreso, completado.progreso)
        assertEquals(info.aprendizId, runBlocking { container.vertical.preferencias().aprendizId })
        assertEquals(info.marcoAplicado, runBlocking { container.vertical.preferencias().marcoAplicado })
        val args = InstrumentationRegistry.getArguments()
        val api = RecorridosApi.crear(args.getString("backendTestUrl") ?: BuildConfig.API_BASE_URL)
        assertEquals(normal, runBlocking { api.obtener(info.aprendizId, normal.recorridoId).validar() })
        // Otro repaso se inicia sólo con otra acción. Volver lo conserva; descartar no borra cobertura.
        esperarTag("ev3_volver")
        ui.onNodeWithTag("ev3_volver").performClick()
        esperarTag("ev3_repasar")
        ui.onNodeWithTag("ev3_repasar").performClick()
        ui.waitUntil(30_000) { ui.onAllNodesWithText("Paso 1 de 3").fetchSemanticsNodes().isNotEmpty() }
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        esperarTag("ev3_descartar")
        ui.onNodeWithTag("ev3_descartar").performClick()
        ui.onNodeWithTag("ev3_descartar_confirmar").performClick()
        esperarTag("ev3_repasar")
        val trasDescarte = runBlocking { container.vertical.cargar() }
        assertEquals(anterior.progreso, trasDescarte.progreso)
        assertNull(trasDescarte.mapa?.activo)
        // Sin activo: queda una consulta al normal real para no ocultar Resumen/feedback.
        assertEquals(normal, trasDescarte.recorrido)
        assertNull(runBlocking { container.vertical.preferencias().ultimoRecorridoId })
        val perfil = container.repositorio.estadoAplicacion.value as com.example.espalearn.model.state.AppUiState.ListoConPerfil
        assertEquals("PruebaF2", perfil.perfil.nick)
        assertTrue(perfil.progreso.etapasCompletadas.isEmpty())
    }

    private fun capturaMapa(nombre: String) {
        ui.waitForIdle()
        val i = InstrumentationRegistry.getInstrumentation()
        File(i.targetContext.cacheDir, nombre).outputStream().use {
            requireNotNull(i.uiAutomation.takeScreenshot()).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun mapaRealDeDosBloquesConsultaHistoriaSinCrearYRetomaElSegundo() {
        val inicios = AtomicInteger()
        val container = iniciarAppAislada(version = "mapa-android-6-v1") { real ->
            object : RecorridosApi by real {
                override suspend fun crear(aprendiz: String, entrada: InicioDto): RecorridoDto {
                    inicios.incrementAndGet(); return real.crear(aprendiz, entrada)
                }
            }
        }
        esperarTag("ev3_mapa")
        ui.onNodeWithTag("ev3_mapa").performScrollToNode(hasTestTag("ev3_nodo_2"))
        ui.onNodeWithTag("ev3_nodo_2").performClick()
        ui.onNodeWithText("Bloque 2").assertExists()
        ui.onNodeWithTag("ev3_palabras_bloque").assertDoesNotExist()
        ui.onNodeWithTag("ev3_ficha_abrir").assertDoesNotExist()
        assertEquals(0, inicios.get())
        ui.onNodeWithTag("ev3_ficha_cerrar").performScrollTo().performClick()
        for (etapa in 0..2) {
            esperarTag("ev3_abrir"); ui.onNodeWithTag("ev3_abrir").performClick(); recorrerEtapa(etapa)
        }
        esperarTag("ev3_volver"); ui.onNodeWithTag("ev3_volver").performClick()
        esperarTag("ev3_mapa")
        val antes = runBlocking { container.vertical.preferencias() }
        val primero = runBlocking { requireNotNull(container.vertical.cargar().mapa).bloques.first().asignacion!! }
        ui.onNodeWithTag("ev3_mapa").performScrollToNode(hasTestTag("ev3_nodo_1"))
        ui.onNodeWithTag("ev3_nodo_1").performClick()
        primero.palabras.forEach { ui.onNodeWithText(it.textoEspanol).assertExists() }
        ui.onNodeWithTag("ev3_ficha_abrir").assertDoesNotExist()
        assertEquals(1, inicios.get())
        assertEquals(antes, runBlocking { container.vertical.preferencias() })
        ui.onNodeWithTag("ev3_ficha_cerrar").performScrollTo().performClick()
        ui.onNodeWithTag("ev3_mapa").performScrollToNode(hasTestTag("ev3_nodo_2"))
        ui.onNodeWithTag("ev3_nodo_2").performClick()
        ui.onNodeWithTag("ev3_palabras_bloque").assertDoesNotExist()
        assertEquals(1, inicios.get())
        ui.onNodeWithTag("ev3_ficha_abrir").performScrollTo().performClick()
        recorrerEtapa(0)
        esperarTag("ev3_abrir")
        val despues = runBlocking { container.vertical.cargar() }
        assertEquals(3, despues.progreso.completadasUnicas)
        assertEquals(2, inicios.get())
        assertEquals(primero, despues.mapa!!.bloques.first().asignacion)
        assertEquals(com.example.espalearn.domain.ev3.EstadoBloqueMapa.EN_CURSO, despues.mapa.bloques[1].estado)
        assertTrue(primero.recorrido.palabraIds.none { it in despues.mapa.bloques[1].asignacion!!.recorrido.palabraIds })
        capturaMapa("mapa-android-vista.png")
        ui.onNodeWithTag("ev3_nodo_2").performClick()
        ui.onNodeWithTag("ev3_palabras_bloque").assertExists()
        capturaMapa("mapa-android-ficha.png")
        ui.onNodeWithTag("ev3_ficha_cerrar").performScrollTo().performClick()
        val idSegundo = despues.mapa.bloques[1].asignacion!!.recorrido.recorridoId
        ui.onNodeWithTag("ev3_abrir").performClick()
        esperarTag("opcion_0")
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        esperarTag("ev3_abrir")
        assertEquals(idSegundo, runBlocking { container.vertical.cargar().mapa!!.activo!!.recorrido.recorridoId })
        assertEquals(2, inicios.get())
    }

    @Test fun recuperaInicioYCierreRealesCuandoSePierdeLaRespuestaDespuesDelCommit() {
        val inicios = AtomicInteger()
        val cierres = AtomicInteger()
        val leidosInicio = AtomicInteger()
        val leidosCierre = AtomicInteger()
        val container = iniciarAppAislada { real ->
            // El servidor recibe y confirma las escrituras; sólo se descarta su respuesta en el cliente.
            object : RecorridosApi by real {
                override suspend fun crear(aprendiz: String, entrada: InicioDto): RecorridoDto {
                    inicios.incrementAndGet()
                    real.crear(aprendiz, entrada)
                    throw SocketTimeoutException("Respuesta de inicio descartada en prueba")
                }
                override suspend fun consultarInicio(aprendiz: String, solicitud: String): RecorridoDto {
                    leidosInicio.incrementAndGet()
                    return real.consultarInicio(aprendiz, solicitud)
                }
                override suspend fun cerrar(aprendiz: String, id: String, etapa: String, entrada: CierreDto): RecorridoDto {
                    cierres.incrementAndGet()
                    real.cerrar(aprendiz, id, etapa, entrada)
                    throw SocketTimeoutException("Respuesta de cierre descartada en prueba")
                }
                override suspend fun consultarCierre(aprendiz: String, id: String, etapa: String): ConfirmacionDto {
                    leidosCierre.incrementAndGet()
                    return real.consultarCierre(aprendiz, id, etapa)
                }
            }
        }
        esperarTag("ev3_abrir")
        ui.onNodeWithTag("ev3_abrir").performClick()
        for (paso in 1..3) {
            ui.waitUntil(30_000) { ui.onAllNodesWithText("Paso $paso de 3").fetchSemanticsNodes().isNotEmpty() }
            esperarTag("sesion_continuar")
            ui.onNodeWithTag("sesion_continuar").performClick()
        }
        esperarTag("ev3_cierre_continuar")
        ui.onNodeWithTag("ev3_cierre_continuar").performClick()
        esperarTag("ev3_abrir")
        assertEquals(1, inicios.get())
        assertEquals(1, leidosInicio.get())
        assertEquals(1, cierres.get())
        assertEquals(1, leidosCierre.get())
        val estado = runBlocking { container.vertical.cargar() }
        assertEquals(listOf(Etapa.DESCUBRIR), estado.recorrido?.etapasConfirmadas)
        assertEquals(Etapa.CON_APOYO, estado.recorrido?.etapaPendiente)
        assertEquals(0, estado.progreso.completadasUnicas)
    }

    @Test fun volverYCancelarConservanRecorridoSoloConfirmarDescarta() {
        val container = iniciarAppAislada()
        esperarTag("ev3_abrir")
        ui.onNodeWithTag("ev3_abrir").performClick()
        for (paso in 1..3) {
            ui.waitUntil(30_000) { ui.onAllNodesWithText("Paso $paso de 3").fetchSemanticsNodes().isNotEmpty() }
            esperarTag("sesion_continuar")
            ui.onNodeWithTag("sesion_continuar").performClick()
        }
        esperarTag("ev3_cierre_continuar")
        ui.onNodeWithTag("ev3_cierre_continuar").performClick()
        esperarTag("ev3_abrir")
        val anterior = runBlocking { requireNotNull(container.vertical.cargar().recorrido) }
        val aprendiz = runBlocking { container.vertical.preferencias().aprendizId }
        assertEquals(listOf(Etapa.DESCUBRIR), anterior.etapasConfirmadas)

        ui.onNodeWithTag("ev3_abrir").performClick()
        esperarTag("opcion_0")
        ui.runOnIdle { ui.activity.onBackPressedDispatcher.onBackPressed() }
        esperarTag("ev3_descartar")
        ui.onNodeWithTag("ev3_descartar").performClick()
        ui.onNodeWithText("Cancelar").performClick()
        ui.onNodeWithTag("ev3_descartar_confirmar").assertDoesNotExist()
        assertEquals(anterior, runBlocking { container.vertical.cargar().recorrido })

        ui.onNodeWithTag("ev3_descartar").performClick()
        ui.onNodeWithTag("ev3_descartar_confirmar").performClick()
        ui.waitUntil(30_000) { ui.onAllNodesWithText("Comenzar recorrido").fetchSemanticsNodes().isNotEmpty() }
        esperarTag("ev3_abrir")
        ui.onNodeWithTag("ev3_abrir").assertIsEnabled()
        ui.onNodeWithTag("ev3_descartar").assertDoesNotExist()
        runBlocking {
            assertNull(container.vertical.cargar().recorrido)
            assertEquals(0, container.vertical.cargar().progreso.completadasUnicas)
            assertEquals(aprendiz, container.vertical.preferencias().aprendizId)
            assertNull(container.vertical.preferencias().ultimoRecorridoId)
            val perfil = container.repositorio.estadoAplicacion.value as com.example.espalearn.model.state.AppUiState.ListoConPerfil
            assertEquals("PruebaF2", perfil.perfil.nick)
        }
        ui.onNodeWithTag("ev3_abrir").performClick()
        ui.waitUntil(30_000) { ui.onAllNodesWithText("Paso 1 de 3").fetchSemanticsNodes().isNotEmpty() }
        val nuevo = runBlocking { requireNotNull(container.vertical.cargar().recorrido) }
        assertNotEquals(anterior.recorridoId, nuevo.recorridoId)
        assertEquals(anterior.palabraIds.toSet(), nuevo.palabraIds.toSet())
    }
}
