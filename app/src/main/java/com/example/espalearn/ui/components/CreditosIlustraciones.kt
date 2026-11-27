package com.example.espalearn.ui.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.espalearn.R

/** Atribución consultable sin red ni dependencia de un recorrido o permiso LAN. */
@Composable
fun CreditosIlustraciones() {
    var abierto by rememberSaveable { mutableStateOf(false) }
    var licencia by rememberSaveable { mutableStateOf(false) }
    OutlinedButton(onClick = { licencia = false; abierto = true },
        modifier = Modifier.testTag("ev3_creditos")) { Text("Créditos de ilustraciones") }
    if (abierto) {
        val recursos = LocalResources.current
        val texto = remember(recursos, licencia) {
            recursos.openRawResource(if (licencia) R.raw.openmoji_license else R.raw.openmoji_creditos)
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
        AlertDialog(onDismissRequest = { abierto = false },
            title = { Text(if (licencia) "CC BY-SA 4.0" else "Créditos OpenMoji") },
            text = {
                SelectionContainer(Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
                    Text(texto)
                }
            },
            confirmButton = { TextButton(onClick = { abierto = false },
                modifier = Modifier.testTag("ev3_creditos_cerrar")) { Text("Cerrar") } },
            dismissButton = { TextButton(onClick = { licencia = !licencia }) {
                Text(if (licencia) "Ver créditos" else "Ver licencia completa")
            } })
    }
}
