package com.example.espalearn.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class PerfilValidatorTest {

    // --- Nick: límites de longitud en puntos de código ---

    @Test
    fun `nick de 3 puntos de codigo es valido`() {
        assertNull(PerfilValidator.validarNick("ana"))
    }

    @Test
    fun `nick de 20 puntos de codigo es valido`() {
        assertNull(PerfilValidator.validarNick("a".repeat(20)))
    }

    @Test
    fun `nick de 2 puntos de codigo es rechazado`() {
        assertNotNull(PerfilValidator.validarNick("ab"))
    }

    @Test
    fun `nick de 21 puntos de codigo es rechazado`() {
        assertNotNull(PerfilValidator.validarNick("a".repeat(21)))
    }

    // --- Nick: caracteres permitidos y excluidos ---

    @Test
    fun `nick vacio es rechazado`() {
        assertNotNull(PerfilValidator.validarNick(""))
    }

    @Test
    fun `nick con espacio es rechazado`() {
        assertNotNull(PerfilValidator.validarNick("an a"))
    }

    @Test
    fun `nick con guion es rechazado`() {
        assertNotNull(PerfilValidator.validarNick("an-a"))
    }

    @Test
    fun `nick con emoji es rechazado`() {
        assertNotNull(PerfilValidator.validarNick("ana\uD83D\uDE00"))
    }

    @Test
    fun `nick solo numerico es valido`() {
        assertNull(PerfilValidator.validarNick("12345"))
    }

    @Test
    fun `nick con letras espanolas es valido`() {
        assertNull(PerfilValidator.validarNick("ñandú"))
    }

    @Test
    fun `nick con letras turcas es valido`() {
        assertNull(PerfilValidator.validarNick("Şükrü"))
    }

    @Test
    fun `nick con digito no ascii es rechazado`() {
        // ٣ es un dígito árabe-índico: es dígito, pero no ASCII 0-9.
        assertNotNull(PerfilValidator.validarNick("a٣b"))
    }

    // --- Nick: normalización NFC ---

    @Test
    fun `nick se normaliza con NFC`() {
        val descompuesto = "n\u0303andu" // n + tilde combinante
        assertEquals("ñandu", PerfilValidator.normalizarNick(descompuesto))
        assertNull(PerfilValidator.validarNick(descompuesto))
    }

    // --- Fecha de nacimiento y edad calculada ---

    private val hoy = LocalDate.of(2030, 6, 15)

    @Test
    fun `fecha que cumple 7 hoy es valida`() {
        assertNull(PerfilValidator.validarFechaNacimiento(LocalDate.of(2023, 6, 15), hoy))
    }

    @Test
    fun `fecha que todavia tiene 6 es rechazada`() {
        assertNotNull(PerfilValidator.validarFechaNacimiento(LocalDate.of(2023, 6, 16), hoy))
    }

    @Test
    fun `fecha que cumple 10 hoy es valida`() {
        assertNull(PerfilValidator.validarFechaNacimiento(LocalDate.of(2020, 6, 15), hoy))
    }

    @Test
    fun `vispera de 11 anos sigue siendo valida`() {
        assertNull(PerfilValidator.validarFechaNacimiento(LocalDate.of(2019, 6, 16), hoy))
        assertEquals(10, PerfilValidator.calcularEdad(LocalDate.of(2019, 6, 16), hoy))
    }

    @Test
    fun `fecha que cumple 11 hoy es rechazada`() {
        assertNotNull(PerfilValidator.validarFechaNacimiento(LocalDate.of(2019, 6, 15), hoy))
    }

    @Test
    fun `fecha ausente es rechazada`() {
        assertNotNull(PerfilValidator.validarFechaNacimiento(null, hoy))
    }

    @Test
    fun `fecha futura es rechazada`() {
        assertNotNull(PerfilValidator.validarFechaNacimiento(LocalDate.of(2030, 6, 16), hoy))
    }

    @Test
    fun `29 de febrero cumple el 1 de marzo en ano no bisiesto`() {
        val nacimiento = LocalDate.of(2020, 2, 29)

        assertEquals(7, PerfilValidator.calcularEdad(nacimiento, LocalDate.of(2028, 2, 28)))
        assertEquals(8, PerfilValidator.calcularEdad(nacimiento, LocalDate.of(2028, 2, 29)))
        assertEquals(8, PerfilValidator.calcularEdad(nacimiento, LocalDate.of(2029, 2, 28)))
        assertEquals(9, PerfilValidator.calcularEdad(nacimiento, LocalDate.of(2029, 3, 1)))
    }

    @Test
    fun `edad confirmada devuelve el entero calculado`() {
        assertEquals(8, PerfilValidator.edadConfirmada(LocalDate.of(2022, 5, 10), hoy))
        assertNull(PerfilValidator.edadConfirmada(LocalDate.of(2019, 6, 15), hoy))
        assertNull(PerfilValidator.edadConfirmada(null, hoy))
    }

    // --- Validación completa ---

    @Test
    fun `validacion completa expone ambos errores`() {
        val errores = PerfilValidator.validar("ab", null, hoy)
        assertNotNull(errores.nick)
        assertNotNull(errores.fechaNacimiento)
    }

    @Test
    fun `validacion completa sin errores`() {
        val errores = PerfilValidator.validar("Deniz123", LocalDate.of(2022, 5, 10), hoy)
        assertNull(errores.nick)
        assertNull(errores.fechaNacimiento)
        assertEquals(false, errores.hayErrores)
    }
}
