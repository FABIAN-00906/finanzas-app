package com.fabianmarin.finanzas.ui.work

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.domain.work.WorkDayStatus
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter

/** Resumen de "Mi trabajo" en el inicio: lo de esta semana y la proyección del mes. */
@Composable
fun WorkHomeCard(onOpenWork: () -> Unit, modifier: Modifier = Modifier, viewModel: WorkViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.isLoading) return

    Column(
        modifier = modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .bouncyClickable(onClick = onOpenWork)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Work, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Mi trabajo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val week = state.week?.period
        val month = state.monthOutlook?.period
        if (!state.isConfigured || week == null || month == null) {
            Text(
                "¿Te pagan por día? Calcula cuánto te haces cada semana y en el mes, sin contar festivos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@Column
        }
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (week.projectedCents > 0) "Esta semana te vas a hacer" else "Esta semana te hiciste",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(MoneyFormatter.format(week.totalCents), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Este mes", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    MoneyFormatter.format(month.totalCents),
                    style = MaterialTheme.typography.titleSmall,
                    color = FinanzasTheme.colors.income,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            week.days.forEach { day ->
                val color = when (day.status) {
                    WorkDayStatus.WORKED -> FinanzasTheme.colors.income
                    WorkDayStatus.PLANNED -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    WorkDayStatus.HOLIDAY -> FinanzasTheme.colors.warning
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(color))
                    Spacer(Modifier.height(4.dp))
                    Text(
                        DayInitials.getValue(day.date.dayOfWeek),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (day.date == state.today) MaterialTheme.colorScheme.primary else Color.Unspecified,
                        fontWeight = if (day.date == state.today) FontWeight.Bold else FontWeight.Normal,
                    )
                }
            }
        }
    }
}
