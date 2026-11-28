package com.example.espalearn.model

import java.time.LocalDate

/**
 * Perfil confirmado y guardado.
 *
 * [nick] llega ya normalizado con NFC por la lógica de validación.
 * [edad] es la edad simulada derivada al guardar, siempre dentro del rango
 * acordado para un perfil con fecha; en perfiles legados se conserva el
 * entero anterior como compatibilidad.
 * [avatar] referencia el archivo privado confirmado o el predeterminado;
 * nunca se persiste un bitmap ni un contexto.
 * [fechaNacimiento] es la fecha civil ficticia (ISO al persistir). Es null
 * en perfiles creados antes de esta versión: no se inventa una fecha.
 */
data class Perfil(
    val nick: String,
    val edad: Int,
    val avatar: AvatarRef,
    val fechaNacimiento: LocalDate? = null
)
