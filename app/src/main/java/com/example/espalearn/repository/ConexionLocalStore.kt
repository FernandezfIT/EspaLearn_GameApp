package com.example.espalearn.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.espalearn.data.remote.RecorridosApi
import com.example.espalearn.domain.ConexionLan
import kotlinx.coroutines.flow.first
import okhttp3.Dns
import okhttp3.OkHttpClient
import java.io.IOException
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicReference

/** Archivo separado: cambiar servidor nunca reescribe perfil, UUID, progreso, marco o Room. */
val Context.dataStoreConexionLocal: DataStore<Preferences> by preferencesDataStore(name = "espalearn_conexion_local")

class ConexionLocalStore(private val store: DataStore<Preferences>) {
    private val clave = stringPreferencesKey("ipv4_pc")
    private val destino = AtomicReference<String?>(null)
    private val clienteLazy = lazy {
        RecorridosApi.clientePredeterminado().newBuilder()
            .dns(object : Dns {
                override fun lookup(hostname: String): List<InetAddress> {
                    if (hostname != ConexionLan.HOST) throw UnknownHostException("Host no permitido en demo local")
                    val ip = destino.get() ?: throw UnknownHostException("Configura la dirección del PC")
                    // getByAddress no consulta DNS. La entrada ya está limitada a RFC1918.
                    val bytes = ip.split('.').map { it.toInt().toByte() }.toByteArray()
                    return listOf(InetAddress.getByAddress(bytes))
                }
            })
            .followRedirects(false).followSslRedirects(false)
            .addInterceptor { chain ->
                val url = chain.request().url
                if (url.scheme != "http" || url.host != ConexionLan.HOST || url.port != ConexionLan.PUERTO ||
                    url.username.isNotEmpty() || url.password.isNotEmpty() || !url.encodedPath.startsWith("/api/v1/")) {
                    throw IOException("Destino no permitido en demo local")
                }
                chain.proceed(chain.request())
            }.build()
    }
    val cliente: OkHttpClient get() = clienteLazy.value

    suspend fun cargar(): String? {
        val guardada = store.data.first()[clave]?.let(ConexionLan::validarIp)
        destino.set(guardada)
        return guardada
    }

    suspend fun guardar(ip: String): String {
        val valida = ConexionLan.validarIp(ip)
        store.edit { it[clave] = valida }
        destino.set(valida)
        if (clienteLazy.isInitialized()) {
            // Mismo host lógico: no reutilizar sockets de la IP anterior ni reintentar escrituras.
            cliente.dispatcher.cancelAll()
            cliente.connectionPool.evictAll()
        }
        return valida
    }
}
