package com.fabianmarin.finanzas.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import kotlin.math.cos
import kotlin.math.sin

private const val GRADIENT_CYCLE_MS = 9_000
private const val SHINE_CYCLE_MS = 5_200
private const val SHINE_ALPHA = 0.16f
private const val GLOW_ALPHA = 0.55f
private const val GLOW_ORBIT = 0.7f
private const val GLOW_RADIUS = 1.1f

/**
 * Fondo de las tarjetas principales: el degradado de la marca gira despacio, una luz de color
 * [glow] orbita por dentro y cada tanto cruza un brillo en diagonal.
 * Se dibuja en la fase de dibujo, sin recomponer la tarjeta.
 */
fun Modifier.heroBackground(glow: Color = Color.Unspecified): Modifier = composed {
    val colors = FinanzasTheme.colors.heroGradient
    val light = glow.takeOrElse { FinanzasTheme.colors.glow }
    val transition = rememberInfiniteTransition(label = "hero")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(GRADIENT_CYCLE_MS, easing = LinearEasing)),
        label = "heroAngle",
    )
    val shine by transition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            keyframes {
                durationMillis = SHINE_CYCLE_MS
                -0.5f at 0
                -0.5f at SHINE_CYCLE_MS - 1_400
                1.5f at SHINE_CYCLE_MS
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "heroShine",
    )
    drawBehind {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = maxOf(size.width, size.height) / 2
        val direction = Offset(cos(angle) * radius, sin(angle) * radius)
        drawRect(Brush.linearGradient(colors, start = center - direction, end = center + direction))

        // La luz va al lado contrario del giro del degradado, para que la tarjeta se sienta viva.
        val orbit = Offset(center.x - direction.x * GLOW_ORBIT, center.y - direction.y * GLOW_ORBIT)
        drawRect(
            Brush.radialGradient(
                listOf(light.copy(alpha = GLOW_ALPHA), Color.Transparent),
                center = orbit,
                radius = radius * GLOW_RADIUS,
            ),
        )

        val x = size.width * shine
        val band = size.width * 0.35f
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = SHINE_ALPHA), Color.Transparent),
                start = Offset(x - band, 0f),
                end = Offset(x + band, size.height),
            ),
        )
    }
}

/** Halo de color alrededor de un elemento destacado (botones y mosaicos con fondo de marca). */
fun Modifier.glow(color: Color, shape: Shape, elevation: Dp = 14.dp): Modifier =
    shadow(elevation = elevation, shape = shape, clip = false, ambientColor = color, spotColor = color)
