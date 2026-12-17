package com.fabianmarin.finanzas.domain.statistics

import kotlin.math.atan2
import kotlin.math.sqrt

/** Cálculos para saber qué parte de un gráfico de dona se tocó. El primer segmento empieza arriba (12 en punto). */
object DonutGeometry {

    /**
     * Índice del segmento en el punto ([x], [y]) relativo al centro, o null si el toque cae
     * fuera del anillo entre [innerRadius] y [outerRadius].
     */
    @Suppress("LongParameterList")
    fun segmentAt(values: List<Float>, x: Float, y: Float, innerRadius: Float, outerRadius: Float): Int? {
        val distance = sqrt(x * x + y * y)
        if (distance < innerRadius || distance > outerRadius) return null
        // atan2 mide desde las 3 en punto en sentido horario (y crece hacia abajo); se gira para empezar arriba.
        val degrees = (Math.toDegrees(atan2(y, x).toDouble()).toFloat() + 90f + 360f) % 360f
        return segmentAtAngle(values, degrees)
    }

    /** Índice del segmento que contiene el ángulo [degrees] (0 = arriba, sentido horario). */
    fun segmentAtAngle(values: List<Float>, degrees: Float): Int? {
        val total = values.sum()
        if (total <= 0f) return null
        var end = 0f
        values.forEachIndexed { index, value ->
            end += 360f * value / total
            if (degrees < end) return index
        }
        return values.lastIndex
    }
}
