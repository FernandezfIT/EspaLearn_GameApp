package com.example.espalearn.domain.ev3

/** Los nodos pendientes no contienen un recorrido ni palabras reservadas. */
enum class EstadoBloqueMapa { COMPLETADO, EN_CURSO, DISPONIBLE, BLOQUEADO }

data class PalabraMapa(val palabraId: String, val textoEspanol: String, val imagenClave: String) {
    init { require(listOf(palabraId, textoEspanol, imagenClave).all { it.isNotBlank() }) }
}
data class AsignacionMapa(val recorrido: RecorridoEv3, val palabras: List<PalabraMapa>) {
    init { require(palabras.map { it.palabraId } == recorrido.palabraIds) }
}
data class BloqueMapa(val numero: Int, val estado: EstadoBloqueMapa, val asignacion: AsignacionMapa?) {
    init {
        require(numero > 0)
        when (estado) {
            EstadoBloqueMapa.COMPLETADO, EstadoBloqueMapa.EN_CURSO -> {
                val r = requireNotNull(asignacion).recorrido
                require(r.tipo == TipoRecorrido.NORMAL)
                require((r.estado == EstadoRecorrido.COMPLETADO) == (estado == EstadoBloqueMapa.COMPLETADO))
            }
            EstadoBloqueMapa.DISPONIBLE, EstadoBloqueMapa.BLOQUEADO -> require(asignacion == null)
        }
    }
}

/** Valida la instantánea recibida; no inventa UUID, bloques completados ni progreso local. */
data class MapaRecorridos(val versionCatalogo: String, val progreso: ProgresoEv3,
                          val bloques: List<BloqueMapa>, val repasoActivo: AsignacionMapa?) {
    init {
        require(versionCatalogo.isNotBlank())
        require(bloques.size == progreso.totalPalabras / 3)
        require(bloques.map { it.numero } == (1..bloques.size).toList())
        val completados = bloques.takeWhile { it.estado == EstadoBloqueMapa.COMPLETADO }
        require(completados.size * 3 == progreso.completadasUnicas)
        require(completados.isEmpty() || progreso.primerRecorridoCompletado)
        bloques.drop(completados.size).forEachIndexed { i, b ->
            require(if (i == 0) b.estado in setOf(EstadoBloqueMapa.EN_CURSO, EstadoBloqueMapa.DISPONIBLE)
                    else b.estado == EstadoBloqueMapa.BLOQUEADO)
        }
        val cubiertas = completados.flatMap { requireNotNull(it.asignacion).recorrido.palabraIds }
        require(cubiertas.distinct().size == cubiertas.size)
        val asignaciones = bloques.mapNotNull { it.asignacion } + listOfNotNull(repasoActivo)
        require(asignaciones.map { it.recorrido.recorridoId }.distinct().size == asignaciones.size)
        bloques.firstOrNull { it.estado == EstadoBloqueMapa.EN_CURSO }?.asignacion?.recorrido?.let {
            require(it.versionCatalogo == versionCatalogo && it.palabraIds.none(cubiertas::contains))
        }
        repasoActivo?.recorrido?.let {
            require(progreso.repasoDisponible && it.tipo == TipoRecorrido.REPASO && it.estado == EstadoRecorrido.ACTIVO)
            require(it.versionCatalogo == versionCatalogo && it.palabraIds.all(cubiertas::contains))
        }
        // Un completado puede conservar una versión editorial anterior: no reescribir su historia.
    }
    val bloquePendiente: BloqueMapa? get() = bloques.firstOrNull { it.estado != EstadoBloqueMapa.COMPLETADO }
    val activo: AsignacionMapa? get() = repasoActivo ?: bloques.firstOrNull { it.estado == EstadoBloqueMapa.EN_CURSO }?.asignacion
}
