package com.example.espalearn.ui.screens.bienvenida

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * Bienvenida de entrada por instancia/tarea.
 *
 * Sólo presenta la identidad de EspaLearn y un botón «Entrar»; no lee
 * repositorios, no usa red, no pide servidor ni perfil y no tiene temporizador.
 */
@Composable
fun BienvenidaScreen(
    onEntrar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("bienvenida_raiz"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "EspaLearn",
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Español para niñas y niños turcohablantes",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Una demostración local para aprender jugando.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            Button(
                onClick = onEntrar,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bienvenida_entrar")
            ) {
                Text(text = "Entrar")
            }
        }
    }
}

/**
 * Compuerta mínima de entrada.
 *
 * Conserva si ya se pulsó «Entrar» ante recreación de la Activity, pero no
 * guarda ese estado en el perfil ni en DataStore: es una bienvenida por
 * instancia/tarea, no un onboarding persistido. Mientras no se pulse, el
 * contenido (servidor, perfil y mapa) no se compone.
 */
@Composable
fun BienvenidaGate(
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit
) {
    var entro by rememberSaveable { mutableStateOf(false) }

    if (entro) {
        contenido()
    } else {
        BienvenidaScreen(onEntrar = { entro = true }, modifier = modifier)
    }
}
