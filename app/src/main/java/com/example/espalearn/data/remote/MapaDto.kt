package com.example.espalearn.data.remote

import com.example.espalearn.domain.ev3.*

/** Gson puede devolver null o enums desconocidos: validar antes de dibujar o habilitar acciones. */
data class MapaDto(val versionCatalogo: String?, val totalPalabras: Int?, val completadasUnicas: Int?,
                   val primerRecorridoCompletado: Boolean?, val bloques: List<BloqueMapaDto?>?,
                   val repasoDisponible: Boolean?, val repasoActivo: AsignacionMapaDto?) {
    fun validar(): MapaRecorridos {
        val progreso = ProgresoEv3(requireNotNull(completadasUnicas), requireNotNull(totalPalabras),
            requireNotNull(primerRecorridoCompletado))
        require(requireNotNull(repasoDisponible) == progreso.repasoDisponible)
        return MapaRecorridos(requireNotNull(versionCatalogo), progreso,
            requireNotNull(bloques).map { requireNotNull(it).validar() }, repasoActivo?.validar())
    }
}
data class BloqueMapaDto(val numero: Int?, val estado: EstadoBloqueMapa?, val asignacion: AsignacionMapaDto?) {
    fun validar() = BloqueMapa(requireNotNull(numero), requireNotNull(estado), asignacion?.validar())
}
data class AsignacionMapaDto(val recorrido: RecorridoDto?, val palabras: List<PalabraMapaDto?>?) {
    fun validar() = AsignacionMapa(requireNotNull(recorrido).validar(),
        requireNotNull(palabras).map { requireNotNull(it).validar() })
}
data class PalabraMapaDto(val palabraId: String?, val textoEspanol: String?, val imagenClave: String?) {
    fun validar() = PalabraMapa(requireNotNull(palabraId), requireNotNull(textoEspanol), requireNotNull(imagenClave))
}
