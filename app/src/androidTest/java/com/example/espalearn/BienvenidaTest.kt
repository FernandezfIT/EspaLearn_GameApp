package com.example.espalearn

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.espalearn.ui.screens.bienvenida.BienvenidaGate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Presentación y compuerta de bienvenida con contenido sustituido.
 * No toca DataStore, red, perfil ni el servidor de la demo.
 */
@RunWith(AndroidJUnit4::class)
class BienvenidaTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun muestraIdentidadYNoMontaElContenidoAntesDeEntrar() {
        compose.setContent {
            MaterialTheme {
                BienvenidaGate {
                    Text("contenido del recorrido")
                }
            }
        }

        compose.onNodeWithText("EspaLearn").assertIsDisplayed()
        compose.onNodeWithTag("bienvenida_entrar").assertIsDisplayed()
        compose.onNodeWithText("contenido del recorrido").assertDoesNotExist()
    }

    @Test
    fun entrarMontaElContenidoUnaSolaVez() {
        var montajes = 0
        compose.setContent {
            MaterialTheme {
                BienvenidaGate {
                    LaunchedEffect(Unit) { montajes++ }
                    Text("contenido del recorrido")
                }
            }
        }

        compose.onNodeWithTag("bienvenida_entrar").performClick()

        compose.onNodeWithText("contenido del recorrido").assertIsDisplayed()
        compose.onNodeWithTag("bienvenida_entrar").assertDoesNotExist()
        compose.runOnIdle { assertEquals(1, montajes) }
    }
}
