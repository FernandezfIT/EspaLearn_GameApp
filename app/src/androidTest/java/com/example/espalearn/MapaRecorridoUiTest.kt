package com.example.espalearn

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.espalearn.domain.ev3.*
import com.example.espalearn.model.*
import com.example.espalearn.repository.EstadoVertical
import com.example.espalearn.ui.screens.recorrido.MapaRecorridoScreen
import com.example.espalearn.viewmodel.RecorridoUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

/** Pruebas de interfaz con instantáneas ficticias explícitas; no sustituyen la vertical HTTP real. */
@RunWith(AndroidJUnit4::class)
class MapaRecorridoUiTest {
    @get:Rule val ui = createComposeRule()
    private val perfil = Perfil("PruebaMapa", 8, AvatarRef.Predeterminado)
    private fun asignacion(ids: List<String>, completo: Boolean, tipo: TipoRecorrido = TipoRecorrido.NORMAL) = AsignacionMapa(
        RecorridoEv3(UUID.randomUUID().toString(), "fixture-ui", tipo,
            if (completo) EstadoRecorrido.COMPLETADO else EstadoRecorrido.ACTIVO, ids,
            if (completo) Etapa.entries else listOf(Etapa.DESCUBRIR, Etapa.CON_APOYO)),
        ids.map { PalabraMapa(it, "Texto $it", "ilustracion_pan") })
    private fun estado(mapa: MapaRecorridos) = RecorridoUiState(cargando = false,
        remoto = EstadoVertical(mapa.activo?.recorrido, mapa.progreso, mapa))

    @Test fun futuroNoReservaPalabrasYCincuentaNodosSonDesplazables() {
        val mapa = MapaRecorridos("fixture-ui", ProgresoEv3(0, 150, false), (1..50).map {
            BloqueMapa(it, if (it == 1) EstadoBloqueMapa.DISPONIBLE else EstadoBloqueMapa.BLOQUEADO, null)
        }, null)
        var aperturas = 0
        ui.setContent { MaterialTheme { MapaRecorridoScreen(perfil, estado(mapa), true, false,
            {}, { aperturas++ }, {}, {}, {}, {}, null, null) } }
        ui.onNodeWithTag("ev3_mapa").performScrollToNode(hasTestTag("ev3_nodo_50"))
        ui.onNodeWithTag("ev3_nodo_50").performClick()
        ui.onNodeWithText("Bloque 50").assertExists()
        ui.onNodeWithTag("ev3_palabras_bloque").assertDoesNotExist()
        ui.onNodeWithTag("ev3_ficha_abrir").assertDoesNotExist()
        assertEquals(0, aperturas)
        ui.onNodeWithTag("ev3_ficha_cerrar").performScrollTo().performClick()
        ui.onNodeWithTag("ev3_mapa").performScrollToNode(hasTestTag("ev3_nodo_1"))
        ui.onNodeWithTag("ev3_nodo_1").performClick()
        ui.onNodeWithTag("ev3_palabras_bloque").assertDoesNotExist()
        assertEquals(0, aperturas)
        ui.onNodeWithTag("ev3_ficha_abrir").performScrollTo().performClick()
        assertEquals(1, aperturas)
    }

    @Test fun historicoSoloConsultaYErrorConservaUltimoMapaSinHabilitarAcciones() {
        val primero = asignacion(listOf("a", "b", "c"), true)
        val segundo = asignacion(listOf("d", "e", "f"), false)
        val mapa = MapaRecorridos("fixture-ui", ProgresoEv3(3, 6, true), listOf(
            BloqueMapa(1, EstadoBloqueMapa.COMPLETADO, primero), BloqueMapa(2, EstadoBloqueMapa.EN_CURSO, segundo)), null)
        val actual = mutableStateOf(estado(mapa)); var aperturas = 0
        ui.setContent { MaterialTheme { MapaRecorridoScreen(perfil, actual.value, true, false,
            {}, { aperturas++ }, {}, {}, {}, {}, null, null) } }
        ui.onNodeWithTag("ev3_mapa").performScrollToNode(hasTestTag("ev3_nodo_1"))
        ui.onNodeWithTag("ev3_nodo_1").performClick()
        ui.onNodeWithText("Texto a").assertExists()
        ui.onNodeWithTag("ev3_ficha_abrir").assertDoesNotExist()
        ui.onNodeWithTag("ev3_ficha_cerrar").performScrollTo().performClick()
        ui.runOnIdle { actual.value = actual.value.copy(error = "Fallo de lectura de prueba") }
        ui.onNodeWithTag("ev3_cobertura").assertTextEquals("Palabras recorridas: 3 de 6")
        ui.onNodeWithTag("ev3_abrir").assertIsNotEnabled()
        assertEquals(0, aperturas)
    }

    @Test fun accionPrincipalSigueVisibleConFuenteDobleYAlturaCompacta() {
        val mapa = MapaRecorridos("fixture-ui", ProgresoEv3(0, 3, false),
            listOf(BloqueMapa(1, EstadoBloqueMapa.DISPONIBLE, null)), null)
        var aperturas = 0
        ui.setContent {
            val densidad = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(densidad, 2f)) {
                MaterialTheme {
                    Box(Modifier.fillMaxWidth().height(400.dp)) {
                        MapaRecorridoScreen(perfil, estado(mapa), true, false,
                            {}, { aperturas++ }, {}, {}, {}, {}, null, null)
                    }
                }
            }
        }
        ui.onNodeWithTag("ev3_abrir").assertIsDisplayed().assertIsEnabled().performClick()
        assertEquals(1, aperturas)
    }

    @Test fun repasoActivoTieneAccionPropiaYNoAgregaUnNodoNormal() {
        val normal = asignacion(listOf("a", "b", "c"), true)
        val repaso = asignacion(listOf("c", "a", "b"), false, TipoRecorrido.REPASO)
        val mapa = MapaRecorridos("fixture-ui", ProgresoEv3(3, 3, true), listOf(BloqueMapa(1, EstadoBloqueMapa.COMPLETADO, normal)), repaso)
        var retomados = 0; var nuevos = 0
        ui.setContent { MaterialTheme { MapaRecorridoScreen(perfil, estado(mapa), true, false,
            {}, { retomados++ }, {}, {}, {}, {}, null, { nuevos++ }) } }
        ui.onNodeWithText("Retomar repaso").assertExists()
        ui.onNodeWithTag("ev3_repasar").assertDoesNotExist()
        ui.onNodeWithTag("ev3_nodo_2").assertDoesNotExist()
        ui.onNodeWithTag("ev3_abrir").performClick()
        assertEquals(1, retomados); assertEquals(0, nuevos)
        ui.onNodeWithTag("ev3_cobertura").assertTextEquals("Palabras recorridas: 3 de 3")
    }
}
