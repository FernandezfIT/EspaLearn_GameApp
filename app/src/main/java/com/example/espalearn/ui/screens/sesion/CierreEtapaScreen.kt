package com.example.espalearn.ui.screens.sesion

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.espalearn.domain.ev3.FraseFeedbackEv3
import com.example.espalearn.domain.ev3.OrigenFeedback
import com.example.espalearn.ui.components.PanelFeedback

/** El avance ya se confirmó: esta vista nunca espera la generación para habilitar Continuar. */
@Composable
fun CierreEtapaScreen(etapa: String, frase: FraseFeedbackEv3, onContinuar: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Etapa confirmada", style = MaterialTheme.typography.headlineMedium)
        Text(etapa, style = MaterialTheme.typography.titleMedium)
        FraseDeCierre(frase)
        Button(onClick = onContinuar, modifier = Modifier.fillMaxWidth().testTag("ev3_cierre_continuar")) {
            Text("Continuar")
        }
    }
}

@Composable
fun FraseDeCierre(frase: FraseFeedbackEv3) {
    val origen = if (frase.origen == OrigenFeedback.GROQ) "Frase generada con IA" else "Refuerzo local"
    Box(modifier = Modifier.testTag("ev3_feedback_cierre")) { PanelFeedback(origen, frase.texto) }
}
