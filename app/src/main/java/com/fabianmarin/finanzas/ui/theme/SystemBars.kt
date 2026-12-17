package com.fabianmarin.finanzas.ui.theme

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect

/**
 * Ajusta el color de los íconos de la barra de estado (hora, batería) al fondo de la app.
 * Sin esto Android usa el modo del sistema y, si la app está en otro modo, los íconos quedan
 * negros sobre fondo oscuro o blancos sobre fondo claro.
 */
fun ComponentActivity.applySystemBars(darkBackground: Boolean) {
    val style = if (darkBackground) {
        SystemBarStyle.dark(Color.TRANSPARENT)
    } else {
        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
    }
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
}

/** Sincroniza las barras del sistema con el tema actual de la app. */
@Composable
fun SyncSystemBarsWithTheme(darkTheme: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    DisposableEffect(activity, darkTheme) {
        activity.applySystemBars(darkTheme)
        onDispose {}
    }
}

/** Para pantallas con fondo oscuro propio (como el recap): íconos claros mientras estén visibles. */
@Composable
fun DarkSystemBarsWhileVisible() {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    val themeIsDark = MaterialTheme.colorScheme.isDark
    DisposableEffect(activity) {
        activity.applySystemBars(darkBackground = true)
        onDispose { activity.applySystemBars(themeIsDark) }
    }
}
