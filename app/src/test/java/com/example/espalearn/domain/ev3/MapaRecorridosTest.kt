package com.example.espalearn.domain.ev3

import com.example.espalearn.data.remote.*
import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

/** Contrato remoto no confiable: no degradar datos inválidos a un camino vacío o inventado. */
class MapaRecorridosTest {
    private fun asignacion(ids: List<String> = listOf("a", "b", "c"), completo: Boolean = false,
                           tipo: TipoRecorrido = TipoRecorrido.NORMAL, version: String = "v1", id: String = UUID.randomUUID().toString()) =
        AsignacionMapaDto(RecorridoDto(id, version, tipo, if (completo) EstadoRecorrido.COMPLETADO else EstadoRecorrido.ACTIVO,
            ids, if (completo) listOf("descubrir", "con_apoyo", "menos_apoyo") else emptyList()),
            ids.map { PalabraMapaDto(it, "Texto $it", "imagen_$it") })
    private fun base() = MapaDto("v1", 3, 0, false,
        listOf(BloqueMapaDto(1, EstadoBloqueMapa.DISPONIBLE, null)), false, null)
    private fun completo() = base().copy(completadasUnicas = 3, primerRecorridoCompletado = true,
        bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.COMPLETADO, asignacion(completo = true))), repasoDisponible = true)
    private fun rechaza(dto: MapaDto) { assertThrows(IllegalArgumentException::class.java) { dto.validar() } }

    @Test fun `demo tres palabras tiene un nodo no cincuenta`() {
        val m = base().validar(); assertEquals(1, m.bloques.size); assertNull(m.activo); assertEquals(1, m.bloquePendiente?.numero)
    }
    @Test fun `150 palabras representan cincuenta nodos futuros sin asignar`() {
        val dto = base().copy(totalPalabras = 150, bloques = (1..50).map {
            BloqueMapaDto(it, if (it == 1) EstadoBloqueMapa.DISPONIBLE else EstadoBloqueMapa.BLOQUEADO, null)
        })
        assertEquals(50, dto.validar().bloques.size); assertTrue(dto.validar().bloques.all { it.asignacion == null })
    }
    @Test fun `no admite numero de nodos distinto del catalogo`() = rechaza(base().copy(totalPalabras = 6))
    @Test fun `no admite indices duplicados o no consecutivos`() = rechaza(base().copy(bloques = listOf(BloqueMapaDto(2, EstadoBloqueMapa.DISPONIBLE, null))))
    @Test fun `no admite palabras reservadas en el proximo disponible`() = rechaza(base().copy(bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.DISPONIBLE, asignacion()))))
    @Test fun `enum desconocido no se convierte en disponible`() {
        val text = Gson().toJson(base()).replace("DISPONIBLE", "DESCONOCIDO")
        rechaza(Gson().fromJson(text, MapaDto::class.java))
    }
    @Test fun `bandera de repaso ausente no se inventa`() = rechaza(base().copy(repasoDisponible = null))
    @Test fun `UUID invalido bloquea asignacion`() = rechaza(base().copy(bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.EN_CURSO, asignacion(id = "inventado")))))
    @Test fun `normal historico conserva version anterior sin reescritura`() {
        val dto = completo().copy(bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.COMPLETADO, asignacion(completo = true, version = "v0"))))
        assertEquals("v0", dto.validar().bloques.first().asignacion?.recorrido?.versionCatalogo)
    }
    @Test fun `activo no puede ser de otra version`() = rechaza(base().copy(bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.EN_CURSO, asignacion(version = "v0")))))
    @Test fun `dos completados no pueden repetir palabras`() = rechaza(completo().copy(totalPalabras = 6, completadasUnicas = 6,
        bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.COMPLETADO, asignacion(completo = true)), BloqueMapaDto(2, EstadoBloqueMapa.COMPLETADO, asignacion(completo = true)))))
    @Test fun `activo no puede repetir cobertura normal`() = rechaza(completo().copy(totalPalabras = 6, repasoDisponible = false,
        bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.COMPLETADO, asignacion(completo = true)), BloqueMapaDto(2, EstadoBloqueMapa.EN_CURSO, asignacion()))))
    @Test fun `resumen incompleto no corresponde al trío`() {
        val a = asignacion(); rechaza(base().copy(bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.EN_CURSO, a.copy(palabras = a.palabras!!.take(2))))))
    }
    @Test fun `orden de palabras debe coincidir con recorrido`() {
        val a = asignacion(); rechaza(base().copy(bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.EN_CURSO, a.copy(palabras = a.palabras!!.reversed())))))
    }
    @Test fun `UUID repetido entre bloques no pasa aunque las palabras sean distintas`() {
        val id = UUID.randomUUID().toString()
        rechaza(completo().copy(totalPalabras = 6, completadasUnicas = 6, bloques = listOf(
            BloqueMapaDto(1, EstadoBloqueMapa.COMPLETADO, asignacion(completo = true, id = id)),
            BloqueMapaDto(2, EstadoBloqueMapa.COMPLETADO, asignacion(listOf("d", "e", "f"), true, id = id)))))
    }
    @Test fun `repaso activo es separado de nodos normales`() {
        val m = completo().copy(repasoActivo = asignacion(tipo = TipoRecorrido.REPASO)).validar()
        assertEquals(1, m.bloques.size); assertNull(m.bloquePendiente); assertEquals(TipoRecorrido.REPASO, m.activo?.recorrido?.tipo)
        assertEquals(3, m.progreso.completadasUnicas)
    }
    @Test fun `repaso no concede cobertura normal que falta`() = rechaza(completo().copy(totalPalabras = 6, repasoDisponible = false,
        bloques = completo().bloques!! + BloqueMapaDto(2, EstadoBloqueMapa.DISPONIBLE, null), repasoActivo = asignacion(tipo = TipoRecorrido.REPASO)))
    @Test fun `no hay dos nodos disponibles`() = rechaza(base().copy(totalPalabras = 6, bloques = base().bloques!! + BloqueMapaDto(2, EstadoBloqueMapa.DISPONIBLE, null)))
    @Test fun `completados implican primer normal confirmado`() = rechaza(completo().copy(primerRecorridoCompletado = false))
    @Test fun `bandera de repaso debe corresponder a cobertura`() = rechaza(completo().copy(repasoDisponible = false))
    @Test fun `elementos null no se omiten para ajustar el numero`() = rechaza(base().copy(bloques = listOf(null)))
    @Test fun `texto o imagen vacios no se publican como carta correcta`() {
        val a = asignacion(); val p = a.palabras!!.toMutableList(); p[0] = p[0]!!.copy(imagenClave = "")
        rechaza(base().copy(bloques = listOf(BloqueMapaDto(1, EstadoBloqueMapa.EN_CURSO, a.copy(palabras = p)))))
    }
}
