package com.example.espalearn.domain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.util.TimeZone

/** La selección de Material3 llega en UTC; no debe correrse un día en Chile. */
class FechaCivilTest {

    private lateinit var zonaOriginal: TimeZone

    @Before
    fun guardarZona() {
        zonaOriginal = TimeZone.getDefault()
    }

    @After
    fun restaurarZona() {
        TimeZone.setDefault(zonaOriginal)
    }

    @Test
    fun `ida y vuelta conserva la fecha civil`() {
        val fecha = LocalDate.of(2018, 3, 10)

        assertEquals(fecha, FechaCivil.desdeMillisUtc(FechaCivil.aMillisUtc(fecha)))
    }

    @Test
    fun `seleccion UTC no cambia el dia con zona chilena`() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Santiago"))
        val fecha = LocalDate.of(2018, 3, 10)

        assertEquals(fecha, FechaCivil.desdeMillisUtc(FechaCivil.aMillisUtc(fecha)))
    }

    @Test
    fun `medianoche y final del dia UTC corresponden al mismo dia civil`() {
        val inicio = Instant.parse("2018-03-10T00:00:00Z").toEpochMilli()
        val fin = Instant.parse("2018-03-10T23:59:59Z").toEpochMilli()

        assertEquals(LocalDate.of(2018, 3, 10), FechaCivil.desdeMillisUtc(inicio))
        assertEquals(LocalDate.of(2018, 3, 10), FechaCivil.desdeMillisUtc(fin))
    }
}
