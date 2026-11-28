package com.example.espalearn.domain

import com.example.espalearn.model.state.PerfilErrores
import java.text.Normalizer
import java.time.LocalDate
import java.time.Period

/**
 * Validación centralizada del perfil ficticio (K1). No depende de Compose:
 * la interfaz recibe los errores ya calculados y los representa.
 *
 * Reglas del nick: normalizar con NFC antes de validar, contar puntos de
 * código (no unidades Char), admitir entre 3 y 20 inclusive, y aceptar
 * únicamente letras Unicode o dígitos ASCII 0–9. Sin recorte automático de
 * espacios. Se permite un nick sólo numérico.
 *
 * Edad simulada: se calcula desde la fecha de nacimiento ficticia con
 * [Period.between] y debe quedar entre 7 y 10 inclusive. La fecha "hoy" se
 * recibe como parámetro para poder fijarla en pruebas. La política de
 * `Period.between` para el 29/02 es la regla técnica del perfil ficticio:
 * en un año no bisiesto el nuevo año se cumple el 1 de marzo.
 */
object PerfilValidator {

    const val NICK_MIN = 3
    const val NICK_MAX = 20
    const val EDAD_MIN = 7
    const val EDAD_MAX = 10

    /** Normaliza el nick antes de validar y persistir. */
    fun normalizarNick(nick: String): String = Normalizer.normalize(nick, Normalizer.Form.NFC)

    /**
     * Valida el nick ya normalizado. Devuelve null si es válido o el
     * mensaje de error correspondiente.
     */
    fun validarNick(nickBruto: String): String? {
        val nick = normalizarNick(nickBruto)

        if (nick.isEmpty()) {
            return "Escribe un nick para continuar."
        }

        val puntos = nick.codePointCount(0, nick.length)

        if (puntos < NICK_MIN) {
            return "El nick debe tener al menos $NICK_MIN caracteres."
        }

        if (puntos > NICK_MAX) {
            return "El nick no puede superar los $NICK_MAX caracteres."
        }

        if (!todosCaracteresPermitidos(nick)) {
            return "El nick sólo admite letras y números, sin espacios ni símbolos."
        }

        return null
    }

    /** Años cumplidos entre la fecha ficticia y la fecha de referencia. */
    fun calcularEdad(fechaNacimiento: LocalDate, hoy: LocalDate): Int =
        Period.between(fechaNacimiento, hoy).years

    /**
     * Valida la fecha de nacimiento ficticia con la edad calculada.
     * Devuelve null si es válida o el mensaje de error correspondiente.
     */
    fun validarFechaNacimiento(fechaNacimiento: LocalDate?, hoy: LocalDate): String? {
        if (fechaNacimiento == null) {
            return "Selecciona una fecha de nacimiento ficticia."
        }

        if (fechaNacimiento.isAfter(hoy)) {
            return "La fecha de nacimiento no puede ser futura."
        }

        val edad = calcularEdad(fechaNacimiento, hoy)
        if (edad !in EDAD_MIN..EDAD_MAX) {
            return "La edad calculada debe estar entre $EDAD_MIN y $EDAD_MAX años."
        }

        return null
    }

    /** Errores de campo completos del formulario. */
    fun validar(
        nickBruto: String,
        fechaNacimiento: LocalDate?,
        hoy: LocalDate
    ): PerfilErrores = PerfilErrores(
        nick = validarNick(nickBruto),
        fechaNacimiento = validarFechaNacimiento(fechaNacimiento, hoy)
    )

    /**
     * Convierte la fecha del borrador en la edad confirmada, o null si no es
     * válida. Sólo debe usarse después de validar.
     */
    fun edadConfirmada(fechaNacimiento: LocalDate?, hoy: LocalDate): Int? {
        if (fechaNacimiento == null) return null
        if (validarFechaNacimiento(fechaNacimiento, hoy) != null) return null
        return calcularEdad(fechaNacimiento, hoy)
    }

    private fun todosCaracteresPermitidos(nick: String): Boolean {
        var indice = 0
        while (indice < nick.length) {
            val punto = nick.codePointAt(indice)
            val esLetra = Character.isLetter(punto)
            val esDigitoAscii = punto in '0'.code..'9'.code

            if (!esLetra && !esDigitoAscii) {
                return false
            }

            indice += Character.charCount(punto)
        }
        return true
    }
}
