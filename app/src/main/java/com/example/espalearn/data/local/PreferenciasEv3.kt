package com.example.espalearn.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.example.espalearn.model.Etapa
import com.example.espalearn.domain.ev3.PreferenciasUsuarioEv3
import com.example.espalearn.domain.ev3.TipoRecorrido
import kotlinx.coroutines.flow.first
import java.util.UUID

/** Función: persistir identidad demo y preferencias EV3 sin reemplazar perfil/avatar/progreso EV2. */
class PreferenciasEv3(private val store: DataStore<Preferences>) {
    // Migración atómica/versionada: un marco desbloqueado pero desactivado también se conserva.
    suspend fun leer(): PreferenciasUsuarioEv3 {
        store.edit { p ->
            if (p[IDENTIDAD] == null) p[IDENTIDAD] = UUID.randomUUID().toString()
            if (p[MIGRACION] == null) {
                val etapas = p[stringPreferencesKey("etapas_completadas")].orEmpty().split(',').map { it.trim() }.toSet()
                p[LEGADO] = Etapa.entries.all { it.id in etapas }
                p[MARCO] = p[LEGADO] == true && p[booleanPreferencesKey("marco_aplicado")] == true
                p[MIGRACION] = 1
            }
        }
        val p = store.data.first()
        return PreferenciasUsuarioEv3(requireNotNull(p[IDENTIDAD]), p[ULTIMO], p[LEGADO] == true, p[MARCO] == true)
    }

    // Inicio: conservar la misma petición mientras no se conoce su resultado; no es cola offline.
    data class InicioPendiente(val solicitudId: String, val tipo: TipoRecorrido)

    suspend fun solicitudInicio(tipo: TipoRecorrido = TipoRecorrido.NORMAL): String {
        leer() // Inicializar identidad/legado antes de cualquier escritura de preferencias nuevas.
        val actual = store.edit {
            if (it[SOLICITUD] == null) {
                it[SOLICITUD] = UUID.randomUUID().toString()
                it[TIPO_INICIO] = tipo.name
            } else {
                require((it[TIPO_INICIO] ?: TipoRecorrido.NORMAL.name) == tipo.name) {
                    "Hay un inicio pendiente de otro tipo."
                }
            }
        }
        return requireNotNull(actual[SOLICITUD])
    }
    suspend fun inicioPendiente(): String? = store.data.first()[SOLICITUD]
    suspend fun inicioConTipo(): InicioPendiente? {
        val actual = store.data.first()
        // Las claves de F4 sin tipo pertenecen a NORMAL; nunca convertirlas en un repaso.
        return actual[SOLICITUD]?.let {
            InicioPendiente(it, TipoRecorrido.valueOf(actual[TIPO_INICIO] ?: TipoRecorrido.NORMAL.name))
        }
    }

    suspend fun resolverInicio(solicitud: String, recorrido: String?) {
        store.edit {
            if (it[SOLICITUD] == solicitud) {
                if (recorrido != null) it[ULTIMO] = recorrido
                it.remove(SOLICITUD)
                it.remove(TIPO_INICIO)
            }
        }
    }

    suspend fun recordarRecorrido(id: String) {
        leer()
        store.edit { it[ULTIMO] = id; it.remove(SOLICITUD); it.remove(TIPO_INICIO) }
    }
    /** No limpie otra sesión, la identidad ni una clave de inicio que todavía sea incierta. */
    suspend fun olvidarSiCoincide(id: String) {
        store.edit { if (it[ULTIMO] == id) it.remove(ULTIMO) }
    }
    suspend fun aplicarMarco(aplicado: Boolean) {
        leer()
        store.edit { it[MARCO] = aplicado }
    }

    // Claves nuevas: nunca sobrescribir las claves de perfil ni inferir palabras completadas del legado.
    private companion object {
        val IDENTIDAD = stringPreferencesKey("ev3_aprendiz_id")
        val ULTIMO = stringPreferencesKey("ev3_ultimo_recorrido")
        val SOLICITUD = stringPreferencesKey("ev3_inicio_pendiente")
        val TIPO_INICIO = stringPreferencesKey("ev3_inicio_tipo")
        val MIGRACION = intPreferencesKey("ev3_migracion_version")
        val LEGADO = booleanPreferencesKey("ev3_marco_legado")
        val MARCO = booleanPreferencesKey("ev3_marco_aplicado")
    }
}
