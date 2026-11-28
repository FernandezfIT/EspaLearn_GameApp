package com.example.espalearn.preview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.espalearn.ui.screens.perfil.PerfilScreen
import com.example.espalearn.ui.theme.EspaLearn_turco_espaniolTheme
import java.time.LocalDate
import java.time.Period

@Composable
private fun PerfilEjemplo( // Mantiene texto local y registra que se pulsaron botones. No valida. No navega y no simula un guardado exitoso.
    guardando: Boolean = false,
    fechaInicial: LocalDate? = LocalDate.of(2022, 5, 10),
    errorNick: String? = null,
    errorFecha: String? = null,
    errorGuardado: String? = null
) {
    var nick by remember { mutableStateOf("") }
    var fecha by remember { mutableStateOf(fechaInicial) }
    var mensaje by remember {
        mutableStateOf("DEMO: sin validación, cámara ni guardado.")
    }
    val hoy = LocalDate.of(2030, 6, 15)

    EspaLearn_turco_espaniolTheme {
        // Contenedor que aplica el innerPadding para quede bien centradito
        Scaffold { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                Text(
                    text = mensaje,
                    modifier = Modifier.padding(16.dp)
                )

                PerfilScreen(
                    nick = nick,
                    fechaNacimiento = fecha,
                    edadCalculada = fecha?.let { Period.between(it, hoy).years },
                    onNickChange = { nick = it },
                    onFechaSeleccionada = { fecha = it },
                    onTomarFoto = {
                        mensaje = "DEMO: se solicitó la cámara; no se abrió."
                    },
                    onGuardar = {
                        mensaje = "DEMO: se solicitó guardar; no se guardó."
                    },
                    guardando = guardando,
                    errorNick = errorNick,
                    errorFecha = errorFecha,
                    errorGuardado = errorGuardado,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Preview(name = "Perfil — inicial", showBackground = true)
@Composable
private fun PerfilInicialPreview() {
    PerfilEjemplo()
}

@Preview(name = "Perfil — legado sin fecha", showBackground = true)
@Composable
private fun PerfilLegadoPreview() {
    PerfilEjemplo(fechaInicial = null)
}

@Preview(name = "Perfil — errores sintéticos", showBackground = true)
@Composable
private fun PerfilErroresPreview() {
    PerfilEjemplo(
        fechaInicial = null,
        errorNick = "Introduce un nick ficticio.",
        errorFecha = "Selecciona una fecha de nacimiento ficticia.",
        errorGuardado = "Fallo de escritura de ejemplo."
    )
}

@Preview(name = "Perfil — guardando", showBackground = true)
@Composable
private fun PerfilGuardandoPreview() {
    PerfilEjemplo(guardando = true)
}
