package com.fabianmarin.finanzas.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Teal40,
    onPrimary = Color.White,
    primaryContainer = Teal90,
    onPrimaryContainer = Teal10,
    secondary = Slate50,
    onSecondary = Color.White,
    secondaryContainer = Slate95,
    onSecondaryContainer = Slate20,
    tertiary = Amber40,
    background = Slate98,
    onBackground = Slate10,
    surface = Slate98,
    onSurface = Slate10,
    surfaceVariant = Slate95,
    onSurfaceVariant = Slate50,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBFCFC),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Slate95,
    surfaceContainerHighest = Color(0xFFE3EAE8),
    outline = Slate80,
    outlineVariant = Color(0xFFDDE5E3),
    error = ExpenseLight,
)

private val DarkColors = darkColorScheme(
    primary = Teal80,
    onPrimary = Teal20,
    primaryContainer = Teal30,
    onPrimaryContainer = Teal90,
    secondary = Slate80,
    onSecondary = Slate20,
    secondaryContainer = Slate30,
    onSecondaryContainer = Slate95,
    tertiary = Amber80,
    background = Slate10,
    onBackground = Slate95,
    surface = Slate10,
    onSurface = Slate95,
    surfaceVariant = Slate30,
    onSurfaceVariant = Slate80,
    surfaceContainerLowest = Color(0xFF0A0F0E),
    surfaceContainerLow = Color(0xFF131B1A),
    surfaceContainer = Slate20,
    surfaceContainerHigh = Slate30,
    surfaceContainerHighest = Color(0xFF2D3B39),
    outline = Slate50,
    outlineVariant = Slate30,
    error = ExpenseDark,
)

/** Colores semánticos propios de la app que Material 3 no define. */
@Immutable
data class FinanceColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    val heroGradient: List<Color>,
)

private val LightFinanceColors = FinanceColors(
    income = IncomeLight,
    expense = ExpenseLight,
    warning = WarningLight,
    heroGradient = listOf(Color(0xFF14B8A6), Teal40, Teal30),
)

private val DarkFinanceColors = FinanceColors(
    income = IncomeDark,
    expense = ExpenseDark,
    warning = WarningDark,
    heroGradient = listOf(Color(0xFF115E59), Teal30, Teal20),
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

@Composable
fun FinanzasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    val financeColors = if (darkTheme) DarkFinanceColors else LightFinanceColors

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = FinanzasTypography,
            shapes = FinanzasShapes,
            content = content,
        )
    }
}

/** Acceso cómodo a los colores semánticos: `FinanzasTheme.colors.income`. */
object FinanzasTheme {
    val colors: FinanceColors
        @Composable get() = LocalFinanceColors.current
}
