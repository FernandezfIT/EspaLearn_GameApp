package com.example.espalearn.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.example.espalearn.domain.ConexionLan
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import java.io.IOException
import java.net.UnknownHostException
import org.junit.Assert.*
import org.junit.Test

class ConexionLocalStoreTest {
    @Test fun sinIpNoResuelveNiConsultaDNSExterno() = runTest {
        val conexion = ConexionLocalStore(Memoria())
        assertNull(conexion.cargar())
        assertThrows(UnknownHostException::class.java) { conexion.cliente.dns.lookup(ConexionLan.HOST) }
    }
    @Test fun guardaRecargaYCambiaIPSinCambiarOtrosDatos() = runTest {
        val memoria = Memoria()
        memoria.valor.value = preferencesOf(stringPreferencesKey("perfil_nick") to "Conservar",
            stringPreferencesKey("ev3_aprendiz_id") to "identidad-anterior")
        val conexion = ConexionLocalStore(memoria)
        conexion.guardar("10.1.2.3")
        assertEquals("10.1.2.3", conexion.cliente.dns.lookup(ConexionLan.HOST).single().hostAddress)
        conexion.guardar("192.168.43.20")
        assertEquals("192.168.43.20", conexion.cliente.dns.lookup(ConexionLan.HOST).single().hostAddress)
        assertEquals("192.168.43.20", ConexionLocalStore(memoria).cargar())
        assertEquals("Conservar", memoria.valor.value[stringPreferencesKey("perfil_nick")])
        assertEquals("identidad-anterior", memoria.valor.value[stringPreferencesKey("ev3_aprendiz_id")])
    }
    @Test fun hostAjenoEsRechazadoYNoHayRedireccionesNiRetry() = runTest {
        val conexion = ConexionLocalStore(Memoria())
        conexion.guardar("10.1.2.3")
        assertThrows(UnknownHostException::class.java) { conexion.cliente.dns.lookup("example.org") }
        assertFalse(conexion.cliente.followRedirects)
        assertFalse(conexion.cliente.followSslRedirects)
        assertFalse(conexion.cliente.retryOnConnectionFailure)
    }
    @Test fun entradaInvalidaNoSobrescribeConfiguracion() = runTest {
        val memoria = Memoria(); val conexion = ConexionLocalStore(memoria)
        conexion.guardar("10.1.2.3")
        try { conexion.guardar("8.8.8.8"); fail("No debe aceptar IP pública") }
        catch (_: IllegalArgumentException) { }
        assertEquals("10.1.2.3", ConexionLocalStore(memoria).cargar())
    }
    @Test fun falloDeEscrituraConservaIPAnterior() = runTest {
        val memoria = Memoria(); val conexion = ConexionLocalStore(memoria)
        conexion.guardar("10.1.2.3"); memoria.fallar = true
        try { conexion.guardar("192.168.43.20"); fail("Debe propagar fallo de escritura") }
        catch (_: IOException) { }
        assertEquals("10.1.2.3", conexion.cliente.dns.lookup(ConexionLan.HOST).single().hostAddress)
    }
    private class Memoria : DataStore<Preferences> {
        val valor = MutableStateFlow<Preferences>(emptyPreferences())
        var fallar = false
        override val data: Flow<Preferences> = valor
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
            if (fallar) throw IOException("fixture")
            return transform(valor.value).also { valor.value = it }
        }
    }
}
