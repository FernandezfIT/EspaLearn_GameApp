package com.example.espalearn.ui.screens.conexion

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.espalearn.domain.ConexionLan
import com.example.espalearn.repository.ConexionLocalStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Sólo en demoLocal. No se monta navegación/red hasta leer una configuración existente o guardarla. */
@Composable
fun ConexionLocalRoute(conexion: ConexionLocalStore, modifier: Modifier = Modifier,
                       contenido: @Composable (() -> Unit) -> Unit) {
    var cargada by remember { mutableStateOf(false) }
    var guardada by remember { mutableStateOf<String?>(null) }
    var editar by rememberSaveable { mutableStateOf(false) }
    var ip by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var guardando by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    var intentoLectura by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(intentoLectura) {
        try {
            guardada = conexion.cargar()
            ip = guardada.orEmpty()
            editar = guardada == null
            cargada = true
            error = null
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { error = "No se pudo leer la conexión guardada. Reintenta sin borrar los datos." }
    }
    BackHandler(enabled = editar && guardada != null && !guardando) { editar = false; error = null }
    Box(modifier.fillMaxSize()) {
        if (cargada && guardada != null && !editar) key(revision) {
            contenido { ip = guardada.orEmpty(); error = null; editar = true }
        }
        if (!cargada || editar) Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Servidor local", style = MaterialTheme.typography.headlineMedium)
                Text("Versión de demostración · teléfono y PC en tu punto de acceso.")
                if (!cargada) {
                    if (error == null) CircularProgressIndicator()
                    else {
                        Text(requireNotNull(error), color = MaterialTheme.colorScheme.error)
                        Button(onClick = { error = null; intentoLectura++ }) { Text("Reintentar lectura") }
                    }
                } else {
                    Text("Escribe la IPv4 que muestra el PC. El acceso de la demo utiliza el puerto ${ConexionLan.PUERTO}.")
                    OutlinedTextField(value = ip, onValueChange = { ip = it.take(32); error = null },
                        label = { Text("IP del PC") }, singleLine = true, enabled = !guardando,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth().testTag("lan_ip_pc"))
                    Text("No escribas http://, contraseñas ni claves. Cambiar la conexión conserva tu perfil e identidad; no copia progreso de otro dispositivo.")
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(onClick = {
                        val candidata = try { ConexionLan.validarIp(ip) }
                        catch (e: IllegalArgumentException) { error = e.message; return@Button }
                        guardando = true
                        scope.launch {
                            try {
                                guardada = conexion.guardar(candidata)
                                ip = requireNotNull(guardada)
                                editar = false
                                error = null
                                revision++
                            } catch (e: CancellationException) { throw e }
                            catch (_: Exception) { error = "No se pudo guardar la conexión. Tu perfil sigue intacto." }
                            finally { guardando = false }
                        }
                    }, enabled = !guardando && ip.isNotBlank(), modifier = Modifier.testTag("lan_guardar")) {
                        Text(if (guardando) "Guardando…" else "Guardar y conectar")
                    }
                    if (guardada != null) OutlinedButton(onClick = { editar = false; error = null }, enabled = !guardando) {
                        Text("Cancelar")
                    }
                    Text("El PC y el acceso local deben estar encendidos. Esta versión no usa un servidor en la nube.")
                }
            }
        }
    }
}
