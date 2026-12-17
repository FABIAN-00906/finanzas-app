package com.fabianmarin.finanzas.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.R
import com.fabianmarin.finanzas.ui.theme.Indigo30
import com.fabianmarin.finanzas.ui.theme.Indigo60

/** Degradado fijo de la marca (logo y botón de gasto rápido); no cambia con el tema. */
val RendiBrandGradient = listOf(Indigo60, Indigo30)

/** Logo de Rendi: el mismo diseño del ícono de la app. */
@Composable
fun RendiLogo(modifier: Modifier = Modifier, size: Dp = 72.dp) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.3f))
            .background(Brush.linearGradient(RendiBrandGradient)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = "Logo de Rendi",
            // El vector tiene márgenes de ícono adaptativo; se amplía para llenar la tarjeta.
            modifier = Modifier.fillMaxSize().scale(1.45f),
        )
    }
}
