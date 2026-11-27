package com.example.espalearn.ui.mapping

import org.junit.Assert.*
import org.junit.Test

/** El registro es explícito y no reemplaza el arte ni las claves del catálogo demo. */
class IlustracionOpenMojiUiTest {
    @Test fun `recursos propios sin colision con Canvas`() {
        val entradas = IlustracionOpenMojiUi.entries
        assertEquals(150, entradas.size)
        assertEquals(entradas.size, entradas.map { it.recurso }.toSet().size)
        assertEquals(entradas.size, entradas.map { it.drawable }.toSet().size)
        assertTrue(entradas.all { it.drawable != 0 && it.descripcion.isNotBlank() })
        assertTrue(entradas.none { nueva -> IlustracionUnidadUi.entries.any { it.recurso == nueva.recurso } })
    }

    @Test fun `resuelve solo referencias registradas y conserva el contrato legado`() {
        IlustracionOpenMojiUi.entries.forEach { assertEquals(it, IlustracionOpenMojiUi.desdeRecurso(it.recurso)) }
        assertNull(IlustracionOpenMojiUi.desdeRecurso(null))
        assertNull(IlustracionOpenMojiUi.desdeRecurso("inexistente"))
        assertNull(IlustracionOpenMojiUi.desdeRecurso("ilustracion_pan"))
        assertEquals(IlustracionUnidadUi.PIEZA_HORNEADA, IlustracionUnidadUi.desdeRecurso("ilustracion_pan"))
    }
}
