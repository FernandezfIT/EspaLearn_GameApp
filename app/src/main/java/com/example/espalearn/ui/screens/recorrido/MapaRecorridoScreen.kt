package com.example.espalearn.ui.screens.recorrido

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.espalearn.domain.ev3.*
import com.example.espalearn.model.Etapa
import com.example.espalearn.model.Perfil
import com.example.espalearn.ui.components.*
import com.example.espalearn.viewmodel.RecorridoUiState
import kotlinx.coroutines.flow.first

private val VerdeMapa = Color(0xFF257764)
private val AzulMapa = Color(0xFF495ED7)
private val FondoMapa = Color(0xFFF3F7ED)
private val TintaMapa = Color(0xFF223A3B)
private fun posicion(numero: Int) = listOf(.26f, .52f, .73f, .53f, .29f, .51f, .73f, .48f)[(numero - 1) % 8]
private fun nombre(etapa: Etapa) = when (etapa) {
    Etapa.DESCUBRIR -> "Descubrir"
    Etapa.CON_APOYO -> "Con apoyo"
    Etapa.MENOS_APOYO -> "Menos apoyo"
}

/** Inicio real. Las asignaciones vienen del servidor: los nodos futuros no reservan palabras. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapaRecorridoScreen(perfil: Perfil, estado: RecorridoUiState, puedeConectar: Boolean,
                        marcoLegadoAplicado: Boolean, onPermiso: () -> Unit, onAbrir: () -> Unit,
                        onActualizar: () -> Unit, onPerfil: () -> Unit, onResumen: () -> Unit,
                        onMarco: () -> Unit, onDescartar: ((String) -> Unit)?, onRepasar: (() -> Unit)?,
                        onConfigurarConexion: (() -> Unit)? = null) {
    val mapa = estado.remoto?.mapa
    val interactivo = puedeConectar && !estado.cargando && !estado.operando && estado.error == null && mapa != null
    val activo = mapa?.activo
    val idActivo = activo?.recorrido?.recorridoId
    var bloqueElegido by rememberSaveable(mapa?.versionCatalogo) { mutableStateOf<Int?>(null) }
    var descartar by rememberSaveable(idActivo) { mutableStateOf(false) }
    var opciones by rememberSaveable { mutableStateOf(false) }
    val lista = rememberLazyListState()
    val objetivo = mapa?.bloquePendiente?.numero ?: mapa?.bloques?.size
    LaunchedEffect(mapa?.versionCatalogo, objetivo) {
        if (objetivo != null) {
            val alto = snapshotFlow { lista.layoutInfo.viewportSize.height }.first { it > 0 }
            lista.scrollToItem(objetivo - 1, -(alto / 2 - 66).coerceAtLeast(0))
        }
    }
    LaunchedEffect(estado.cargando, estado.error) {
        if (estado.cargando || estado.error != null) bloqueElegido = null
    }

    if (descartar && interactivo && idActivo != null) AlertDialog(
        onDismissRequest = { descartar = false }, title = { Text("¿Descartar este recorrido?") },
        text = { Text("Se borrarán las etapas de este recorrido incompleto. Tu perfil y los recorridos completados se conservan. La posición quedará disponible otra vez.") },
        confirmButton = { TextButton(onClick = { descartar = false; onDescartar?.invoke(idActivo) },
            modifier = Modifier.testTag("ev3_descartar_confirmar")) { Text("Descartar") } },
        dismissButton = { TextButton(onClick = { descartar = false }) { Text("Cancelar") } })

    if (opciones) AlertDialog(onDismissRequest = { opciones = false }, title = { Text("Perfil y opciones") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Hola, ${perfil.nick}")
                OutlinedButton(onClick = { opciones = false; onPerfil() }, enabled = !estado.operando) { Text("Editar perfil") }
                if (estado.remoto?.recorrido != null) OutlinedButton(onClick = { opciones = false; onResumen() },
                    enabled = interactivo) { Text("Ver resumen") }
                if (estado.marcoDisponible) OutlinedButton(onClick = onMarco, enabled = !estado.operando) {
                    Text(if (estado.marcoAplicado) "Quitar marco" else "Aplicar marco")
                }
                OutlinedButton(onClick = { opciones = false; onActualizar() }, enabled = !estado.operando && puedeConectar) { Text("Actualizar desde servidor") }
                if (onConfigurarConexion != null) OutlinedButton(
                    onClick = { opciones = false; onConfigurarConexion() },
                    enabled = !estado.operando && !estado.cargando,
                    modifier = Modifier.testTag("lan_configurar")) { Text("Servidor local") }
                CreditosIlustraciones()
            }
        }, confirmButton = { TextButton(onClick = { opciones = false }) { Text("Cerrar") } })

    val seleccionado = mapa?.bloques?.find { it.numero == bloqueElegido }
    if (seleccionado != null && interactivo) ModalBottomSheet(onDismissRequest = { bloqueElegido = null }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)
            .testTag("ev3_ficha_bloque"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Bloque ${seleccionado.numero}", style = MaterialTheme.typography.headlineSmall)
            val asignacion = seleccionado.asignacion
            when (seleccionado.estado) {
                EstadoBloqueMapa.BLOQUEADO -> {
                    Text("Completa el bloque ${seleccionado.numero - 1} para llegar aquí.")
                    Text("Sus palabras todavía no están asignadas. Se sortearán al comenzar.")
                }
                EstadoBloqueMapa.DISPONIBLE -> {
                    Text("Tres palabras nuevas, aún sin asignar. El servidor las sorteará al comenzar y conservará el mismo trío durante las tres etapas.")
                    Button(onClick = { bloqueElegido = null; onAbrir() }, modifier = Modifier.testTag("ev3_ficha_abrir")) { Text("Comenzar recorrido") }
                }
                EstadoBloqueMapa.COMPLETADO, EstadoBloqueMapa.EN_CURSO -> {
                    Text(if (seleccionado.estado == EstadoBloqueMapa.COMPLETADO) "Recorrido completado · consulta" else "Tu recorrido en curso")
                    requireNotNull(asignacion)
                    Row(Modifier.fillMaxWidth().testTag("ev3_palabras_bloque"), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        asignacion.palabras.forEach { palabra ->
                            Surface(Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = FondoMapa, contentColor = TintaMapa) {
                                Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    IlustracionVocabulario(palabra.imagenClave, Modifier.height(76.dp))
                                    Text(palabra.textoEspanol, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    Etapa.entries.forEach { etapa ->
                        val confirmada = etapa in asignacion.recorrido.etapasConfirmadas
                        Text("${if (confirmada) "✓" else "○"} ${nombre(etapa)} · ${if (confirmada) "confirmada" else "pendiente"}")
                    }
                    if (seleccionado.estado == EstadoBloqueMapa.EN_CURSO) Button(
                        onClick = { bloqueElegido = null; onAbrir() }, modifier = Modifier.testTag("ev3_ficha_abrir")) {
                        Text("Continuar: ${nombre(requireNotNull(asignacion.recorrido.etapaPendiente))}")
                    } else Text("Las palabras de este bloque no se vuelven a sortear. El repaso se inicia fuera del camino al completar el catálogo.",
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            TextButton(onClick = { bloqueElegido = null }, modifier = Modifier.testTag("ev3_ficha_cerrar")) { Text("Volver al mapa") }
        }
    }

    // El mapa utiliza fondos claros propios incluso si Android activa tema oscuro/dinámico.
    CompositionLocalProvider(LocalContentColor provides TintaMapa) {
    BoxWithConstraints(Modifier.fillMaxSize().background(FondoMapa)) {
        val compacta = maxHeight < 440.dp
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxWidth().background(Color(0xFFFBFDF9)).padding(horizontal = 20.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarImagen(Modifier.size(42.dp), rememberAvatarPainter(perfil.avatar),
                        estado.info?.marcoAplicado ?: marcoLegadoAplicado)
                    Column(Modifier.weight(1f)) {
                        Text("EspaLearn", style = MaterialTheme.typography.titleMedium, color = TintaMapa)
                        if (!compacta) Text("Hola, ${perfil.nick}", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = { opciones = true }, colors = ButtonDefaults.textButtonColors(contentColor = TintaMapa),
                        modifier = Modifier.testTag("ev3_opciones")) { Text("Opciones") }
                }
                if (!compacta) Text("Tu camino", style = MaterialTheme.typography.headlineSmall, color = TintaMapa)
                mapa?.let {
                    if (it.versionCatalogo == "catalogo-150-v1") Text("Catálogo de demostración",
                        modifier = Modifier.testTag("ev3_catalogo_demo"), style = MaterialTheme.typography.labelSmall)
                    if (it.versionCatalogo.startsWith("provisional-")) Text("Catálogo provisional",
                        modifier = Modifier.testTag("ev3_catalogo_provisional"), style = MaterialTheme.typography.labelSmall)
                    Text("Palabras recorridas: ${it.progreso.completadasUnicas} de ${it.progreso.totalPalabras}",
                        modifier = Modifier.testTag("ev3_cobertura"), style = MaterialTheme.typography.bodySmall)
                    if (!compacta) {
                        Text("${it.bloques.count { b -> b.estado == EstadoBloqueMapa.COMPLETADO }} / ${it.bloques.size} bloques · no representa dominio",
                            style = MaterialTheme.typography.labelSmall)
                        LinearProgressIndicator(progress = { it.progreso.completadasUnicas.toFloat() / it.progreso.totalPalabras },
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp), color = VerdeMapa, trackColor = Color(0xFFDCE2FA))
                    }
                }
                if (estado.cargando || estado.operando) LinearProgressIndicator(Modifier.fillMaxWidth().testTag("ev3_cargando_mapa"))
            }
            if (!puedeConectar) {
                Column(Modifier.weight(1f).padding(20.dp)) {
                    Text("Autoriza la conexión con el servidor local para leer el mapa real.")
                    Button(onClick = onPermiso) { Text("Autorizar conexión local") }
                }
            } else {
                estado.error?.let {
                    Text(it, Modifier.padding(horizontal = 20.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.error)
                    if (mapa != null) Text("Último estado consultado. Actualiza para volver a habilitar acciones.",
                        Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.labelSmall)
                }
                estado.aviso?.let { Text(it, Modifier.padding(horizontal = 20.dp), style = MaterialTheme.typography.bodySmall) }
                if (mapa != null) {
                    LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("ev3_mapa"), state = lista,
                        reverseLayout = true, verticalArrangement = Arrangement.spacedBy(0.dp, Alignment.CenterVertically),
                        contentPadding = PaddingValues(vertical = 24.dp)) {
                        items(mapa.bloques, key = { it.numero }) { bloque ->
                            NodoMapa(bloque, mapa, interactivo) { bloqueElegido = bloque.numero }
                        }
                    }
                } else Box(Modifier.weight(1f).fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(if (estado.cargando) "Consultando tu camino…" else "No se pudo cargar el mapa. No se ha reiniciado tu progreso.")
                }
            }
            // Acción real, separada del simple gesto de consultar un nodo.
            Column(Modifier.fillMaxWidth().background(Color(0xFFFBFDF9)).padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (puedeConectar && mapa != null) {
                    if (activo != null || mapa.bloquePendiente != null) {
                        Button(onClick = onAbrir, enabled = interactivo, colors = ButtonDefaults.buttonColors(containerColor = AzulMapa, contentColor = Color.White),
                            shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("ev3_abrir")) {
                            Text(if (activo?.recorrido?.tipo == TipoRecorrido.REPASO) "Retomar repaso"
                                else if (activo != null) "Retomar etapa pendiente" else "Comenzar recorrido")
                        }
                        Text(if (activo?.recorrido?.tipo == TipoRecorrido.REPASO) "Modo repaso · no suma palabras ni concede otro logro."
                            else "Bloque ${mapa.bloquePendiente?.numero} · tres palabras · tres etapas",
                            Modifier.testTag(if (activo?.recorrido?.tipo == TipoRecorrido.REPASO) "ev3_modo_repaso" else "ev3_bloque_actual"),
                            style = MaterialTheme.typography.labelSmall)
                    } else if (mapa.progreso.repasoDisponible && onRepasar != null) {
                        Button(onClick = onRepasar, enabled = interactivo, colors = ButtonDefaults.buttonColors(containerColor = VerdeMapa, contentColor = Color.White),
                            shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().testTag("ev3_repasar")) { Text("Comenzar repaso") }
                        Text("Fuera del camino · no suma palabras ni otro logro", style = MaterialTheme.typography.labelSmall)
                    }
                    if (activo != null && onDescartar != null) TextButton(onClick = { descartar = true }, enabled = interactivo,
                        modifier = Modifier.testTag("ev3_descartar")) { Text("Descartar recorrido") }
                }
                if (estado.error != null || (mapa == null && puedeConectar && !estado.cargando)) OutlinedButton(
                    onClick = onActualizar, enabled = !estado.operando) { Text("Actualizar desde servidor") }
            }
        }
    }
    }
}

@Composable
private fun NodoMapa(bloque: BloqueMapa, mapa: MapaRecorridos, habilitado: Boolean, onClick: () -> Unit) {
    val hecho = bloque.estado == EstadoBloqueMapa.COMPLETADO
    val activo = bloque.estado == EstadoBloqueMapa.EN_CURSO
    val disponible = bloque.estado == EstadoBloqueMapa.DISPONIBLE
    val etapas = bloque.asignacion?.recorrido?.etapasConfirmadas?.size ?: 0
    val texto = if (hecho) "Completado" else if (activo) "Estás aquí · $etapas/3" else if (disponible) "Comenzar" else "Por descubrir"
    val completados = mapa.progreso.completadasUnicas / 3
    BoxWithConstraints(Modifier.fillMaxWidth().height(138.dp)) {
        val ancho = maxWidth
        Canvas(Modifier.fillMaxSize()) {
            fun conexion(vecino: Int, arriba: Boolean) {
                if (vecino !in 1..mapa.bloques.size) return
                val borde = if (arriba) 0f else size.height
                val x = size.width * posicion(bloque.numero)
                val mitadX = size.width * (posicion(bloque.numero) + posicion(vecino)) / 2
                val numeroInferior = minOf(bloque.numero, vecino)
                val pendiente = numeroInferior >= completados + 1
                val color = if (numeroInferior < completados) Color(0xFF79A58B)
                    else if (numeroInferior == completados) Color(0xFFA9B7E6) else Color(0xFFD0DDC7)
                val camino = Path().apply {
                    moveTo(x, 62.dp.toPx()); cubicTo(x, (62.dp.toPx() + borde) / 2, mitadX, borde, mitadX, borde)
                }
                drawPath(camino, color, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round,
                    pathEffect = if (pendiente) PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 12.dp.toPx())) else null))
            }
            conexion(bloque.numero + 1, true); conexion(bloque.numero - 1, false)
        }
        Column(Modifier.offset(x = ancho * posicion(bloque.numero) - 54.dp, y = 18.dp).width(108.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(88.dp), contentAlignment = Alignment.Center) {
                if (activo) Canvas(Modifier.fillMaxSize()) {
                    repeat(3) { i -> drawArc(if (i < etapas) AzulMapa else Color(0xFFD5DFDB), -90f + i * 120f, 108f,
                        false, Offset(4.dp.toPx(), 4.dp.toPx()), Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()),
                        style = Stroke(4.dp.toPx(), cap = StrokeCap.Round)) }
                }
                Button(onClick = onClick, enabled = habilitado, shape = CircleShape,
                    contentPadding = PaddingValues(0.dp), modifier = Modifier.size(66.dp).testTag("ev3_nodo_${bloque.numero}")
                        .semantics { contentDescription = "Bloque ${bloque.numero}. $texto"; stateDescription = "$etapas de 3 etapas confirmadas" },
                    colors = ButtonDefaults.buttonColors(containerColor = if (hecho) VerdeMapa else if (activo) AzulMapa
                        else if (disponible) Color(0xFFFFE49A) else Color(0xFFE1E8DF),
                        contentColor = if (hecho || activo) Color.White else TintaMapa)) {
                    Text(bloque.numero.toString(), fontSize = 22.sp, maxLines = 1, softWrap = false)
                }
                if (hecho || (!activo && !disponible)) Text(if (hecho) "✓" else "🔒", fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.BottomEnd).background(Color.White, CircleShape).padding(4.dp))
            }
            Text(texto, fontSize = 11.sp, color = if (activo) AzulMapa else TintaMapa, maxLines = 2)
        }
    }
}
