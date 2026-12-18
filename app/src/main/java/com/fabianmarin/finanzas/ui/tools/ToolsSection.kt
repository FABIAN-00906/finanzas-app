package com.fabianmarin.finanzas.ui.tools

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.domain.recap.RecapCalculator
import com.fabianmarin.finanzas.domain.streak.AntStreak
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.glow
import com.fabianmarin.finanzas.ui.components.heroBackground
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter

/** Herramientas rápidas del inicio. */
@Composable
fun ToolsSection(viewModel: ToolsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showAfford by rememberSaveable { mutableStateOf(false) }
    var showStreak by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ToolTile(
            emoji = "🤔",
            title = "¿Me alcanza?",
            subtitle = "Antes de comprar",
            modifier = Modifier.weight(1f),
            onClick = { showAfford = true },
        )
        ToolTile(
            emoji = if (state.streak.brokenToday) "🐜" else "🔥",
            title = AntStreak.days(state.streak.currentDays),
            subtitle = "Sin gastos hormiga",
            modifier = Modifier.weight(1f),
            pulse = state.streak.currentDays > 0,
            accent = FinanzasTheme.colors.warning,
            onClick = { showStreak = true },
        )
    }
    if (showAfford) AffordSheet(check = viewModel::checkAffordability, onDismiss = { showAfford = false })
    if (showStreak) StreakDialog(state.streak, onDismiss = { showStreak = false })
}

@Composable
private fun StreakDialog(streak: AntStreak, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Text(if (streak.brokenToday) "🐜" else "🔥", style = MaterialTheme.typography.displaySmall) },
        title = { Text("${AntStreak.days(streak.currentDays)} sin gastos hormiga") },
        text = {
            Text(
                "${streak.message}\n\nCuenta los días seguidos sin gastos pequeños (menos de " +
                    "${MoneyFormatter.format(RecapCalculator.SMALL_EXPENSE_CENTS)}): el tintico, el antojo, la recarga. " +
                    "Sumados son los que más se notan a fin de mes.",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("¡Listo!") } },
    )
}

@Composable
internal fun ToolTile(
    emoji: String,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    pulse: Boolean = false,
    accent: Color = FinanzasTheme.colors.glow,
    onClick: () -> Unit,
) {
    val beat = rememberInfiniteTransition(label = "latido")
    val scale by beat.animateFloat(
        initialValue = 1f,
        targetValue = if (pulse) PULSE_SCALE else 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 700), RepeatMode.Reverse),
        label = "escala",
    )
    Column(
        modifier
            .bouncyClickable(onClick = onClick)
            .glow(accent, MaterialTheme.shapes.extraLarge)
            .clip(MaterialTheme.shapes.extraLarge)
            .heroBackground(glow = accent)
            .padding(16.dp),
    ) {
        Text(
            emoji,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        )
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
    }
}

private const val PULSE_SCALE = 1.18f
