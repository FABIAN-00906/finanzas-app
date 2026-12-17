package com.fabianmarin.finanzas.domain.statistics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DonutGeometryTest {

    private val values = listOf(50f, 25f, 25f)

    @Test
    fun `el angulo cae en el segmento que corresponde`() {
        assertEquals(0, DonutGeometry.segmentAtAngle(values, 10f))
        assertEquals(1, DonutGeometry.segmentAtAngle(values, 200f))
        assertEquals(2, DonutGeometry.segmentAtAngle(values, 359f))
    }

    @Test
    fun `un toque a la derecha del centro es el primer segmento y abajo a la izquierda el segundo`() {
        // Derecha: 90 grados desde arriba, dentro de la primera mitad.
        assertEquals(0, DonutGeometry.segmentAt(values, x = 80f, y = 0f, innerRadius = 60f, outerRadius = 100f))
        // Abajo un poco a la izquierda: unos 200 grados.
        assertEquals(1, DonutGeometry.segmentAt(values, x = -25f, y = 75f, innerRadius = 60f, outerRadius = 100f))
    }

    @Test
    fun `fuera del anillo o sin datos no hay segmento`() {
        assertNull(DonutGeometry.segmentAt(values, x = 10f, y = 10f, innerRadius = 60f, outerRadius = 100f))
        assertNull(DonutGeometry.segmentAt(values, x = 150f, y = 0f, innerRadius = 60f, outerRadius = 100f))
        assertNull(DonutGeometry.segmentAtAngle(listOf(0f, 0f), 10f))
    }
}
