package com.fabianmarin.finanzas.ui.work

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.work.WorkDay
import com.fabianmarin.finanzas.domain.work.WorkDayStatus
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.SpanishLocale
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle

/** Inicial de cada día en el orden de la semana colombiana (lunes primero). */
internal val DayInitials = mapOf(
    DayOfWeek.MONDAY to "L",
    DayOfWeek.TUESDAY to "M",
    DayOfWeek.WEDNESDAY to "X",
    DayOfWeek.THURSDAY to "J",
    DayOfWeek.FRIDAY to "V",
    DayOfWeek.SATURDAY to "S",
    DayOfWeek.SUNDAY to "D",
)

internal fun DayOfWeek.fullName(): String = getDisplayName(TextStyle.FULL, SpanishLocale).replaceFirstChar { it.titlecase(SpanishLocale) }

/** Los siete días de la semana; tocar uno cambia entre trabajado y no trabajado. */
@Composable
internal fun WeekDaysRow(days: List<WorkDay>, onToggle: (WorkDay) -> Unit, onAdjust: (WorkDay) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        days.forEach { day ->
            DayCell(day, onClick = { onToggle(day) }, onLongClick = { onAdjust(day) }, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun DayCell(day: WorkDay, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = FinanzasTheme.colors
    val scheme = MaterialTheme.colorScheme
    val target = when (day.status) {
        WorkDayStatus.WORKED -> colors.income
        WorkDayStatus.PLANNED -> scheme.primary.copy(alpha = 0.14f)
        WorkDayStatus.MISSED -> scheme.surfaceContainerHighest
        WorkDayStatus.HOLIDAY -> colors.warning.copy(alpha = 0.16f)
        WorkDayStatus.OFF -> scheme.surfaceContainer
    }
    val background by animateColorAsState(target, tween(300), label = "day")
    val content = when (day.status) {
        WorkDayStatus.WORKED -> Color.White
        WorkDayStatus.PLANNED -> scheme.primary
        WorkDayStatus.HOLIDAY -> colors.warning
        else -> scheme.onSurfaceVariant
    }
    val custom = if (day.hasCustomAmount) ", ${MoneyFormatter.format(day.amountCents)}${day.mark?.note?.let { " ($it)" }.orEmpty()}" else ""
    val description = "${day.date.dayOfWeek.fullName()} ${day.date.dayOfMonth}: ${statusText(day)}$custom"

    Column(
        modifier = modifier
            .bouncyClickable(onLongClick = onLongClick, onClick = onClick)
            .clip(MaterialTheme.shapes.large)
            .background(background)
            .then(
                if (day.status == WorkDayStatus.PLANNED) {
                    Modifier.border(1.5.dp, scheme.primary.copy(alpha = 0.5f), MaterialTheme.shapes.large)
                } else {
                    Modifier
                },
            )
            .padding(vertical = 10.dp)
            .semantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(DayInitials.getValue(day.date.dayOfWeek), style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.8f))
        Text(
            day.date.dayOfMonth.toString(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = content,
        )
        Spacer(Modifier.height(4.dp))
        if (day.hasCustomAmount) {
            Text(
                MoneyFormatter.formatCompact(day.amountCents).removePrefix("$ "),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = content,
                maxLines = 1,
            )
            return@Column
        }
        Icon(
            imageVector = when (day.status) {
                WorkDayStatus.WORKED -> Icons.Filled.Check
                WorkDayStatus.PLANNED -> Icons.Filled.Schedule
                WorkDayStatus.MISSED -> Icons.Filled.Close
                WorkDayStatus.HOLIDAY -> Icons.Filled.Celebration
                WorkDayStatus.OFF -> Icons.Filled.Close
            },
            contentDescription = null,
            tint = content.copy(alpha = if (day.status == WorkDayStatus.OFF) 0.35f else 1f),
            modifier = Modifier.size(16.dp),
        )
    }
}

internal fun statusText(day: WorkDay): String = when (day.status) {
    WorkDayStatus.WORKED -> "trabajado"
    WorkDayStatus.PLANNED -> "por trabajar"
    WorkDayStatus.MISSED -> "no trabajado"
    WorkDayStatus.HOLIDAY -> "festivo, no se cuenta"
    WorkDayStatus.OFF -> "libre"
}

/** Leyenda de colores de los días. */
@Composable
internal fun DaysLegend(modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)) {
        LegendDot(FinanzasTheme.colors.income, "Trabajado")
        LegendDot(MaterialTheme.colorScheme.primary, "Por trabajar")
        LegendDot(FinanzasTheme.colors.warning, "Festivo")
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Pregunta por el sábado de la semana: la app no lo cuenta hasta que el usuario
 * diga si trabajó (o si va a trabajar).
 */
@Composable
internal fun OptionalDayPrompt(
    day: WorkDay,
    today: LocalDate,
    dailyRateCents: Long,
    onAnswer: (worked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val past = !day.date.isAfter(today)
    val dayName = day.date.dayOfWeek.fullName().lowercase(SpanishLocale)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            if (past) "¿Trabajaste el $dayName ${day.date.dayOfMonth}?" else "¿Vas a trabajar el $dayName ${day.date.dayOfMonth}?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "No lo cuento hasta que me digas. Si es que sí, sumo ${MoneyFormatter.format(dailyRateCents)}.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onAnswer(true) }, modifier = Modifier.weight(1f).pressFeedback()) {
                Text(if (past) "Sí, trabajé" else "Sí, voy a ir", textAlign = TextAlign.Center)
            }
            OutlinedButton(onClick = { onAnswer(false) }, modifier = Modifier.weight(1f).pressFeedback()) {
                Text(if (past) "No trabajé" else "No voy", textAlign = TextAlign.Center)
            }
        }
    }
}
