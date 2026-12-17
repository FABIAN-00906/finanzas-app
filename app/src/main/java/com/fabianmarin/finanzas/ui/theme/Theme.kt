package com.fabianmarin.finanzas.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.fabianmarin.finanzas.domain.model.ThemeMode

private val LightColors = lightColorScheme(
    primary = Violet40,
    onPrimary = Color.White,
    primaryContainer = Violet90,
    onPrimaryContainer = Violet10,
    secondary = Fuchsia40,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFAE8FF),
    onSecondaryContainer = Color(0xFF4A044E),
    tertiary = Teal40,
    background = Mist97,
    onBackground = Ink10,
    surface = Mist97,
    onSurface = Ink10,
    surfaceVariant = Mist95,
    onSurfaceVariant = Ink50,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCFBFF),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Mist95,
    surfaceContainerHighest = Color(0xFFE6E1F5),
    outline = Ink80,
    outlineVariant = Color(0xFFE4DFF2),
    error = ExpenseLight,
)

private val DarkColors = darkColorScheme(
    primary = Violet80,
    onPrimary = Violet20,
    primaryContainer = Violet30,
    onPrimaryContainer = Violet90,
    secondary = Fuchsia80,
    onSecondary = Color(0xFF4A044E),
    secondaryContainer = Color(0xFF701A75),
    onSecondaryContainer = Color(0xFFFAE8FF),
    tertiary = Teal80,
    background = Ink10,
    onBackground = Mist95,
    surface = Ink10,
    onSurface = Mist95,
    surfaceVariant = Ink25,
    onSurfaceVariant = Ink80,
    surfaceContainerLowest = Color(0xFF0A0712),
    surfaceContainerLow = Ink15,
    surfaceContainer = Ink20,
    surfaceContainerHigh = Ink25,
    surfaceContainerHighest = Ink30,
    outline = Ink50,
    outlineVariant = Ink30,
    error = ExpenseDark,
)

/** Colores semánticos propios de la app que Material 3 no define. */
@Immutable
data class FinanceColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val heroGradient: List<Color>,
    /** Degradados para tarjetas destacadas (recap, plan, etc.). */
    val accentGradients: List<List<Color>>,
)

private val LightFinanceColors = FinanceColors(
    income = IncomeLight,
    expense = ExpenseLight,
    warning = WarningLight,
    heroGradient = listOf(Violet50, Fuchsia40, Orange40),
    accentGradients = listOf(
        listOf(Violet50, Fuchsia40),
        listOf(Color(0xFF0EA5E9), Violet50),
        listOf(Fuchsia40, Orange40),
        listOf(Teal40, Color(0xFF0EA5E9)),
        listOf(Orange40, Color(0xFFEAB308)),
        listOf(Color(0xFFE11D48), Fuchsia40),
    ),
)

private val DarkFinanceColors = FinanceColors(
    income = IncomeDark,
    expense = ExpenseDark,
    warning = WarningDark,
    heroGradient = listOf(Color(0xFF5B21B6), Color(0xFF86198F), Color(0xFFC2410C)),
    accentGradients = listOf(
        listOf(Color(0xFF5B21B6), Color(0xFF86198F)),
        listOf(Color(0xFF0369A1), Color(0xFF5B21B6)),
        listOf(Color(0xFF86198F), Color(0xFFC2410C)),
        listOf(Color(0xFF0F766E), Color(0xFF0369A1)),
        listOf(Color(0xFFC2410C), Color(0xFFA16207)),
        listOf(Color(0xFFBE123C), Color(0xFF86198F)),
    ),
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val ColorAnimation: AnimationSpec<Color> = tween(durationMillis = 550)

@Composable
private fun Color.animated(label: String): Color {
    val value by animateColorAsState(this, ColorAnimation, label = label)
    return value
}

/** Anima todos los colores del esquema para que el cambio claro/oscuro sea una transición suave. */
@Composable
private fun ColorScheme.animated(): ColorScheme = copy(
    primary = primary.animated("primary"),
    onPrimary = onPrimary.animated("onPrimary"),
    primaryContainer = primaryContainer.animated("primaryContainer"),
    onPrimaryContainer = onPrimaryContainer.animated("onPrimaryContainer"),
    secondary = secondary.animated("secondary"),
    onSecondary = onSecondary.animated("onSecondary"),
    secondaryContainer = secondaryContainer.animated("secondaryContainer"),
    onSecondaryContainer = onSecondaryContainer.animated("onSecondaryContainer"),
    tertiary = tertiary.animated("tertiary"),
    background = background.animated("background"),
    onBackground = onBackground.animated("onBackground"),
    surface = surface.animated("surface"),
    onSurface = onSurface.animated("onSurface"),
    surfaceVariant = surfaceVariant.animated("surfaceVariant"),
    onSurfaceVariant = onSurfaceVariant.animated("onSurfaceVariant"),
    surfaceContainerLowest = surfaceContainerLowest.animated("surfaceContainerLowest"),
    surfaceContainerLow = surfaceContainerLow.animated("surfaceContainerLow"),
    surfaceContainer = surfaceContainer.animated("surfaceContainer"),
    surfaceContainerHigh = surfaceContainerHigh.animated("surfaceContainerHigh"),
    surfaceContainerHighest = surfaceContainerHighest.animated("surfaceContainerHighest"),
    outline = outline.animated("outline"),
    outlineVariant = outlineVariant.animated("outlineVariant"),
    error = error.animated("error"),
)

@Composable
private fun FinanceColors.animated(): FinanceColors = copy(
    income = income.animated("income"),
    expense = expense.animated("expense"),
    warning = warning.animated("warning"),
    heroGradient = heroGradient.mapIndexed { i, c -> c.animated("hero$i") },
)

@Composable
fun FinanzasTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colors = (if (darkTheme) DarkColors else LightColors).animated()
    val financeColors = (if (darkTheme) DarkFinanceColors else LightFinanceColors).animated()

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = FinanzasTypography,
            shapes = FinanzasShapes,
            content = content,
        )
    }
}

/** Indica si el tema activo es oscuro (útil para elegir íconos). */
val ColorScheme.isDark: Boolean
    get() = background.red + background.green + background.blue < 1.5f

/** Acceso cómodo a los colores semánticos: `FinanzasTheme.colors.income`. */
object FinanzasTheme {
    val colors: FinanceColors
        @Composable get() = LocalFinanceColors.current
}
