package com.fabianmarin.finanzas.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.statistics.DonutGeometry

/** Anillo de progreso animado con contenido centrado (por ejemplo un porcentaje). */
@Composable
fun ProgressRing(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 120.dp,
    strokeWidth: Dp = 12.dp,
    content: @Composable () -> Unit = {},
) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(progress) {
        animated.animateTo(progress.coerceIn(0f, 1f), animationSpec = tween(durationMillis = 900))
    }
    val tapModifier = if (onSegmentClick == null) {
        Modifier
    } else {
        Modifier.pointerInput(segments) {
            detectTapGestures { offset ->
                val stroke = strokeWidth.toPx()
                val outer = this.size.width / 2f
                onSegmentClick(
                    DonutGeometry.segmentAt(
                        values = segments.map { it.value },
                        x = offset.x - outer,
                        y = offset.y - this.size.height / 2f,
                        innerRadius = outer - stroke * 1.6f,
                        outerRadius = outer,
                    ),
                )
            }
        }
    }
    Box(modifier = modifier.size(size).then(tapModifier), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val diameter = this.size.minDimension - stroke
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(diameter, diameter)
            drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * animated.value,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

/** Segmento de un gráfico de dona. */
data class DonutSegment(val value: Float, val color: Color)

/**
 * Gráfico de dona animado. Los valores se normalizan automáticamente.
 * Si se pasa [onSegmentClick], tocar un segmento lo selecciona (y tocar el centro quita la selección).
 */
@Composable
fun DonutChart(
    segments: List<DonutSegment>,
    trackColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    strokeWidth: Dp = 26.dp,
    selectedIndex: Int? = null,
    onSegmentClick: ((Int?) -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(segments) {
        animated.snapTo(0f)
        animated.animateTo(1f, animationSpec = tween(durationMillis = 900))
    }
    val total = segments.sumOf { it.value.toDouble() }.toFloat()
    val tapModifier = if (onSegmentClick == null) {
        Modifier
    } else {
        Modifier.pointerInput(segments) {
            detectTapGestures { offset ->
                val stroke = strokeWidth.toPx()
                val outer = this.size.width / 2f
                onSegmentClick(
                    DonutGeometry.segmentAt(
                        values = segments.map { it.value },
                        x = offset.x - outer,
                        y = offset.y - this.size.height / 2f,
                        innerRadius = outer - stroke * 1.6f,
                        outerRadius = outer,
                    ),
                )
            }
        }
    }
    Box(modifier = modifier.size(size).then(tapModifier), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            val diameter = this.size.minDimension - stroke
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(diameter, diameter)
            drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            if (total > 0f) {
                // Pequeña separación entre segmentos cuando hay más de uno.
                val gap = if (segments.size > 1) 1.5f else 0f
                var start = -90f
                segments.forEachIndexed { index, segment ->
                    val sweep = 360f * (segment.value / total) * animated.value
                    if (sweep > gap) {
                        val dimmed = selectedIndex != null && selectedIndex != index
                        drawArc(
                            color = if (dimmed) segment.color.copy(alpha = 0.3f) else segment.color,
                            startAngle = start + gap / 2,
                            sweepAngle = sweep - gap,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(stroke, cap = StrokeCap.Butt),
                        )
                    }
                    start += sweep
                }
            }
        }
        content()
    }
}

/** Grupo de barras para una etiqueta del eje X (por ejemplo un mes). */
data class BarGroup(val label: String, val values: List<Float>)

/** Gráfico de barras agrupadas animado con etiquetas inferiores. Con [onGroupClick] cada grupo se puede tocar. */
@Composable
fun GroupedBarChart(
    groups: List<BarGroup>,
    colors: List<Color>,
    labelColor: Color,
    gridColor: Color,
    modifier: Modifier = Modifier,
    highlightIndex: Int = -1,
    onGroupClick: ((Int) -> Unit)? = null,
) {
    val animated = remember { Animatable(0f) }
    LaunchedEffect(groups) {
        animated.snapTo(0f)
        animated.animateTo(1f, animationSpec = tween(durationMillis = 800))
    }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall
    val maxValue = groups.flatMap { it.values }.maxOrNull()?.takeIf { it > 0f } ?: 1f

    val tapModifier = if (onGroupClick == null || groups.isEmpty()) {
        Modifier
    } else {
        Modifier.pointerInput(groups) {
            detectTapGestures { offset ->
                val index = (offset.x / (size.width.toFloat() / groups.size)).toInt().coerceIn(0, groups.lastIndex)
                onGroupClick(index)
            }
        }
    }
    Canvas(modifier.then(tapModifier)) {
        val labelHeight = 20.dp.toPx()
        val chartHeight = size.height - labelHeight
        val groupWidth = size.width / groups.size.coerceAtLeast(1)
        val barsPerGroup = colors.size.coerceAtLeast(1)
        val barWidth = (groupWidth * 0.6f) / barsPerGroup
        val corner = CornerRadius(barWidth / 3, barWidth / 3)

        // Líneas guía horizontales
        repeat(4) { i ->
            val y = chartHeight * i / 3f
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }

        groups.forEachIndexed { groupIndex, group ->
            val groupStart = groupIndex * groupWidth + groupWidth * 0.2f
            group.values.forEachIndexed { barIndex, value ->
                val height = (value / maxValue) * chartHeight * animated.value
                val color = colors[barIndex % colors.size]
                val alpha = if (highlightIndex == -1 || highlightIndex == groupIndex) 1f else 0.45f
                drawRoundRect(
                    color = color.copy(alpha = alpha),
                    topLeft = Offset(groupStart + barIndex * barWidth, chartHeight - height),
                    size = Size(barWidth * 0.85f, height),
                    cornerRadius = corner,
                )
            }
            val measured = textMeasurer.measure(group.label, labelStyle.copy(color = labelColor))
            drawText(
                textLayoutResult = measured,
                topLeft = Offset(
                    x = groupIndex * groupWidth + (groupWidth - measured.size.width) / 2,
                    y = chartHeight + (labelHeight - measured.size.height) / 2,
                ),
            )
        }
    }
}
