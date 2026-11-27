package com.example.espalearn

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.espalearn.ui.components.CreditosIlustraciones
import com.example.espalearn.ui.components.IlustracionVocabulario
import com.example.espalearn.ui.mapping.IlustracionOpenMojiUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Decodifica los ciento cincuenta PNG empaquetados y permite consultar licencia sin backend. */
@RunWith(AndroidJUnit4::class)
class IlustracionesLocalesTest {
    @get:Rule val ui = createComposeRule()

    @Test fun ilustracionesRegistradasSeMuestranConSuDescripcionLocal() {
        val elegida = mutableStateOf(IlustracionOpenMojiUi.entries.first())
        ui.setContent { MaterialTheme { IlustracionVocabulario(elegida.value.recurso) } }
        IlustracionOpenMojiUi.entries.forEach { imagen ->
            ui.runOnIdle { elegida.value = imagen }
            ui.onNodeWithContentDescription(imagen.descripcion).assertIsDisplayed()
        }
    }

    @Test fun creditosYLicenciaSePuedenAbrirYCerrarSinConectar() {
        ui.setContent { MaterialTheme { CreditosIlustraciones() } }
        ui.onNodeWithTag("ev3_creditos").performClick()
        ui.onNodeWithText("Créditos OpenMoji").assertIsDisplayed()
        ui.onNodeWithText("Miriam Vollmeier", substring = true).assertExists()
        ui.onNodeWithText("Hend Hourani", substring = true).assertExists()
        ui.onNodeWithText("Sofie Ascherl", substring = true).assertExists()
        ui.onNodeWithText("Selina Bauder", substring = true).assertExists()
        ui.onNodeWithText("Jonas Roßner", substring = true).assertExists()
        ui.onNodeWithText("Laura Schießer", substring = true).assertExists()
        ui.onNodeWithText("Tonia Reinhardt", substring = true).assertExists()
        ui.onNodeWithText("2709", substring = true).assertExists()
        ui.onNodeWithText("Nadja Grün", substring = true).assertExists()
        ui.onNodeWithText("Guemil Project", substring = true).assertExists()
        ui.onNodeWithText("Kris Kowal", substring = true).assertExists()
        ui.onNodeWithText("Julian Grüneberg", substring = true).assertExists()
        ui.onNodeWithText("Yasmin Abdullahi", substring = true).assertExists()
        ui.onNodeWithText("Jonas Dunkel", substring = true).assertExists()
        ui.onNodeWithText("https://creativecommons.org/licenses/by-sa/4.0/", substring = true).assertExists()
        ui.onNodeWithText("Ver licencia completa").performClick()
        ui.onNodeWithText("Attribution-ShareAlike 4.0 International", substring = true).assertExists()
        ui.onNodeWithTag("ev3_creditos_cerrar").performClick()
        ui.onNodeWithText("Créditos OpenMoji").assertDoesNotExist()
        ui.onNodeWithTag("ev3_creditos").assertIsEnabled()
    }
}
