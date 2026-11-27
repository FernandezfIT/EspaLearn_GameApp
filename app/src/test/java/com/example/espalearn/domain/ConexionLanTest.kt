package com.example.espalearn.domain

import org.junit.Assert.*
import org.junit.Test

class ConexionLanTest {
    @Test fun aceptaSoloLosTresBloquesPrivados() {
        for (ip in listOf("10.23.45.67", "172.16.0.1", "172.31.255.254", "192.168.43.20"))
            assertEquals(ip, ConexionLan.validarIp(ip))
    }
    @Test fun canonizaEspaciosYCerosSinUsarDNS() {
        assertEquals("10.1.2.3", ConexionLan.validarIp(" 010.001.002.003 "))
    }
    @Test fun rechazaPublicasLoopbackYEnlacesLocales() {
        for (ip in listOf("8.8.8.8", "127.0.0.1", "169.254.1.1", "172.15.1.1", "172.32.1.1", "0.0.0.0"))
            assertThrows(IllegalArgumentException::class.java) { ConexionLan.validarIp(ip) }
    }
    @Test fun rechazaUrlsPuertosCredencialesIPv6YEntradasMalformadas() {
        for (ip in listOf("", "10.1.2.256", "10.1.2", "10.1.2.3.4", "http://10.1.2.3", "10.1.2.3:8081",
            "usuario@10.1.2.3", "espalearn.test", "::1", "10.1.2.-1"))
            assertThrows(IllegalArgumentException::class.java) { ConexionLan.validarIp(ip) }
    }
}
