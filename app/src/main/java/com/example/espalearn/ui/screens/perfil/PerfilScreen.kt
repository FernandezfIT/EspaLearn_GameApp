package com.example.espalearn.ui.screens.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.espalearn.domain.FechaCivil
import com.example.espalearn.ui.components.AvatarImagen
import com.example.espalearn.ui.components.CampoPerfil
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/*
 * Recibe borrador, errores, estado de guardado y funciones. Los errores de campo,
 * captura y guardado están separados porque representan problemas distintos.
 *
 * La fecha de nacimiento ficticia es la fuente de verdad del formulario; la
 * edad que se muestra es un valor calculado de sólo lectura, nunca una segunda
 * entrada editable.
 */

@Composable
fun PerfilScreen(
    nick: String,
    fechaNacimiento: LocalDate?,
    edadCalculada: Int?,
    onNickChange: (String) -> Unit,
    onFechaSeleccionada: (LocalDate?) -> Unit,
    onTomarFoto: () -> Unit,
    onGuardar: () -> Unit,
    modifier: Modifier = Modifier,
    editando: Boolean = false,
    guardando: Boolean = false,
    errorNick: String? = null,
    errorFecha: String? = null,
    errorCaptura: String? = null,
    errorGuardado: String? = null,
    avatarPainter: Painter? = null,
    marcoAplicado: Boolean = false
) {
    var mostrarSelector by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (editando) "Editar perfil" else "Crear perfil",
                style = MaterialTheme.typography.headlineMedium
            )

            Text(
                text = "Usa un nick y una fecha de nacimiento ficticios.",
                style = MaterialTheme.typography.bodyMedium
            )

            AvatarImagen(
                painter = avatarPainter,
                marcoAplicado = marcoAplicado,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            OutlinedButton(
                onClick = onTomarFoto,
                enabled = !guardando,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(text = "Tomar foto")
            }

            Text(
                text = "Fotografía únicamente una ilustración autorizada.",
                style = MaterialTheme.typography.bodySmall
            )

            if (errorCaptura != null) {
                Text(
                    text = "No se pudo tomar la foto: $errorCaptura",
                    color = MaterialTheme.colorScheme.error
                )
            }

            CampoPerfil(
                value = nick,
                onValueChange = onNickChange,
                label = "Nick ficticio",
                errorMessage = errorNick,
                enabled = !guardando
            )

            FechaNacimientoSelector(
                fechaNacimiento = fechaNacimiento,
                edadCalculada = edadCalculada,
                error = errorFecha,
                enabled = !guardando,
                onAbrir = { mostrarSelector = true }
            )

            if (errorGuardado != null) {
                Text(
                    text = "No se pudo guardar: $errorGuardado",
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = onGuardar,
                enabled = !guardando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (guardando) "Guardando…" else "Guardar perfil"
                )
            }
        }
    }

    if (mostrarSelector) {
        SelectorFechaDialog(
            fechaInicial = fechaNacimiento,
            onCancelar = { mostrarSelector = false },
            onConfirmar = { fecha ->
                mostrarSelector = false
                onFechaSeleccionada(fecha)
            }
        )
    }
}

@Composable
private fun FechaNacimientoSelector(
    fechaNacimiento: LocalDate?,
    edadCalculada: Int?,
    error: String?,
    enabled: Boolean,
    onAbrir: () -> Unit
) {
    val formato = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "Fecha de nacimiento ficticia",
            style = MaterialTheme.typography.labelLarge
        )

        OutlinedButton(
            onClick = onAbrir,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("perfil_fecha")
        ) {
            Text(
                text = fechaNacimiento?.format(formato) ?: "Fecha no registrada"
            )
        }

        Text(
            text = if (edadCalculada != null) {
                "Edad calculada: $edadCalculada años"
            } else {
                "Edad calculada: —"
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.testTag("perfil_edad_calculada")
        )

        if (error != null) {
            Text(
                text = "Error: $error",
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/**
 * Diálogo de selección. Cancelar conserva la fecha ya aceptada en el
 * borrador; confirmar entrega la fecha elegida (o null si no se eligió).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectorFechaDialog(
    fechaInicial: LocalDate?,
    onCancelar: () -> Unit,
    onConfirmar: (LocalDate?) -> Unit
) {
    val estado = rememberDatePickerState(
        initialSelectedDateMillis = fechaInicial?.let(FechaCivil::aMillisUtc)
    )

    DatePickerDialog(
        onDismissRequest = onCancelar,
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirmar(estado.selectedDateMillis?.let(FechaCivil::desdeMillisUtc))
                }
            ) {
                Text(text = "Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) {
                Text(text = "Cancelar")
            }
        }
    ) {
        DatePicker(state = estado, showModeToggle = false)
    }
}
