package com.example.espalearn.domain

/** Destino lógico fijo: la política HTTP no necesita habilitar todos los hosts. */
object ConexionLan {
    const val HOST = "espalearn.test"
    const val PUERTO = 8081
    const val BASE_URL = "http://$HOST:$PUERTO/"

    /** Sólo IPv4 RFC1918 literal. No DNS externo, credenciales, esquemas ni puertos en el campo. */
    fun validarIp(entrada: String): String {
        val texto = entrada.trim()
        require(Regex("[0-9]{1,3}(\\.[0-9]{1,3}){3}").matches(texto)) {
            "Escribe sólo la IPv4 del PC, por ejemplo 192.168.43.20."
        }
        val partes = texto.split('.').map { it.toInt() }
        require(partes.all { it in 0..255 }) { "La dirección IPv4 no es válida." }
        require(partes[0] == 10 || (partes[0] == 172 && partes[1] in 16..31) ||
            (partes[0] == 192 && partes[1] == 168)) { "Utiliza una dirección privada de la red local del PC." }
        return partes.joinToString(".")
    }
}
