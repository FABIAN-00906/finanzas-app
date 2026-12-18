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

internal val LightColors = lightColorScheme(
    primary = Indigo50,
    onPrimary = Color.White,
    primaryContainer = Indigo90,
    onPrimaryContainer = Indigo10,
    secondary = Emerald40,
    onSecondary = Color.White,
    secondaryContainer = Emerald90,
    onSecondaryContainer = Emerald30,
    tertiary = Indigo30,
    background = Slate98,
    onBackground = Slate100,
    surface = Slate98,
    onSurface = Slate100,
    surfaceVariant = Slate95,
    onSurfaceVariant = Slate50,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Slate95,
    surfaceContainerHighest = Slate90,
    outline = Slate80,
    outlineVariant = Slate90,
    error = ExpenseLight,
)

internal val DarkColors = darkColorScheme(
    primary = Indigo80,
    onPrimary = Indigo10,
    primaryContainer = Indigo30,
    onPrimaryContainer = Indigo90,
    secondary = Emerald80,
    onSecondary = Emerald30,
    secondaryContainer = Emerald30,
    onSecondaryContainer = Emerald90,
    tertiary = Indigo80,
    background = Slate10,
    onBackground = Slate95,
    surface = Slate10,
    onSurface = Slate95,
    surfaceVariant = Slate25,
    onSurfaceVariant = Slate70,
    surfaceContainerLowest = Slate5,
    surfaceContainerLow = Slate15,
    surfaceContainer = Slate15,
    surfaceContainerHigh = Slate20,
    surfaceContainerHighest = Slate30,
    outline = Slate50,
    outlineVariant = Slate25,
    error = ExpenseDark,
)

/** Colores semánticos propios de la app que Material 3 no define. */
@Immutable
data class FinanceColors(
    val income: Color,
    val expense: Color,
    val warning: Color,
    /** Degradado de la tarjeta principal (balance). */
    val heroGradient: List<Color>,
    /** Variantes del mismo tono de marca para tarjetas destacadas (plan, recap). Siempre llevan texto blanco. */
    val brandGradients: List<List<Color>>,
    /** Brillo que recorre las tarjetas principales. */
    val glow: Color,
    /** Color propio de cada sección de la barra inferior. */
    val sections: SectionAccents,
)

/** Acento vivo de cada sección: se usa en la barra inferior y en los brillos de su pantalla. */
@Immutable
data class SectionAccents(val home: Color, val history: Color, val payments: Color, val budgets: Color, val analysis: Color)

private val LightFinanceColors = FinanceColors(
    income = IncomeLight,
    expense = ExpenseLight,
    warning = WarningLight,
    heroGradient = listOf(Indigo50, Indigo30),
    brandGradients = listOf(
        listOf(Indigo50, Indigo30),
        listOf(Indigo40, Indigo20),
        listOf(Indigo60, Indigo40),
        listOf(Indigo30, Indigo10),
    ),
    glow = Violet50,
    sections = SectionAccents(home = Indigo50, history = Sky50, payments = Violet50, budgets = Emerald40, analysis = Amber50),
)

private val DarkFinanceColors = FinanceColors(
    income = IncomeDark,
    expense = ExpenseDark,
    warning = WarningDark,
    heroGradient = listOf(Indigo40, Indigo20),
    brandGradients = listOf(
        listOf(Indigo40, Indigo20),
        listOf(Indigo30, Indigo10),
        listOf(Indigo50, Indigo30),
        listOf(Indigo20, Slate10),
    ),
    glow = Violet80,
    sections = SectionAccents(home = Indigo80, history = Sky80, payments = Violet80, budgets = Emerald80, analysis = Amber80),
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
    brandGradients = brandGradients.mapIndexed { i, gradient -> gradient.mapIndexed { j, c -> c.animated("brand$i$j") } },
    glow = glow.animated("glow"),
    sections = SectionAccents(
        home = sections.home.animated("home"),
        history = sections.history.animated("history"),
        payments = sections.payments.animated("payments"),
        budgets = sections.budgets.animated("budgets"),
        analysis = sections.analysis.animated("analysis"),
    ),
)

@Composable
fun FinanzasTheme(themeMode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val darkTheme = themeMode.isDarkTheme()
    SyncSystemBarsWithTheme(darkTheme)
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

/** Resuelve si el modo elegido se ve oscuro (en automático sigue al sistema). */
@Composable
fun ThemeMode.isDarkTheme(): Boolean = when (this) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/** Indica si el tema activo es oscuro (útil para elegir íconos). */
val ColorScheme.isDark: Boolean
    get() = background.red + background.green + background.blue < 1.5f

/** Acceso cómodo a los colores semánticos: `FinanzasTheme.colors.income`. */
object FinanzasTheme {
    val colors: FinanceColors
        @Composable get() = LocalFinanceColors.current
}
