package com.example.espalearn.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Conversión explícita entre la fecha civil y el milisegundo que usa el
 * selector de Material3.
 *
 * El selector devuelve `selectedDateMillis` referido a UTC. Interpretarlo con
 * la zona local (por ejemplo, Chile) puede guardar el día anterior; por eso
 * aquí siempre se usa [ZoneOffset.UTC] en ambos sentidos.
 */
object FechaCivil {

    fun desdeMillisUtc(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    fun aMillisUtc(fecha: LocalDate): Long =
        fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}
