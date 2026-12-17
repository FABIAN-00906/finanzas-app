package com.fabianmarin.finanzas.ui.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.statistics.DaySpending
import com.fabianmarin.finanzas.domain.statistics.SpendingCalendar
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import java.time.LocalDate

private val WeekDays = listOf("L", "M", "M", "J", "V", "S", "D")

/** Mapa de calor del mes: entre más oscuro el día, más se gastó. Tocar un día muestra el detalle. */
@Composable
fun SpendingCalendarCard(calendar: SpendingCalendar, today: LocalDate = LocalDate.now()) {
    var selected by remember(calendar.month) { mutableStateOf<DaySpending?>(null) }
    val expense = FinanzasTheme.colors.expense
    val empty = MaterialTheme.colorScheme.surfaceContainerHighest

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row {
                WeekDays.forEach { day ->
                    Text(
                        day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val cells: List<DaySpending?> = List(calendar.leadingBlanks) { null } + calendar.days
            cells.chunked(7).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(vertical = 2.dp)) {
                    (0 until 7).forEach { index ->
                        val day = week.getOrNull(index)
                        Box(Modifier.weight(1f).aspectRatio(1f)) {
                            if (day != null) {
                                DayCell(
                                    day = day,
                                    color = if (day.expenseCents ==
                                        0L
                                    ) {
                                        empty
                                    } else {
                                        lerp(expense.copy(alpha = 0.25f), expense, day.intensity)
                                    },
                                    isToday = day.date == today,
                                    isSelected = day == selected,
                                    onClick = { selected = if (selected == day) null else day },
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val detail = selected
            if (detail != null) {
                Text(detail.date.friendlyName(today).replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.titleSmall)
                Text(
                    if (detail.expenseCents == 0L) {
                        "Ese día no gastaste nada 🎉"
                    } else {
                        "Gastaste ${MoneyFormatter.format(
                            detail.expenseCents,
                        )} en ${detail.count} ${if (detail.count == 1) "movimiento" else "movimientos"}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val maxDay = calendar.maxDay
                Text(
                    buildString {
                        append("${calendar.daysWithoutSpending} días sin gastos")
                        maxDay?.let {
                            append(" · el día más caro fue el ${it.date.dayOfMonth} (${MoneyFormatter.formatCompact(it.expenseCents)})")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Menos", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                listOf(0f, 0.33f, 0.66f, 1f).forEach { level ->
                    Spacer(Modifier.width(4.dp))
                    Box(
                        Modifier
                            .size(12.dp)
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(if (level == 0f) empty else lerp(expense.copy(alpha = 0.25f), expense, level)),
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text("Más", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DayCell(day: DaySpending, color: Color, isToday: Boolean, isSelected: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    val description = if (day.expenseCents == 0L) {
        "Día ${day.date.dayOfMonth}, sin gastos"
    } else {
        "Día ${day.date.dayOfMonth}, gastaste ${MoneyFormatter.format(day.expenseCents)}"
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(shape)
            .background(color)
            .border(
                width = if (isSelected || isToday) 2.dp else 0.dp,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onSurface
                } else if (isToday) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Transparent
                },
                shape = shape,
            )
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            day.date.dayOfMonth.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = if (day.intensity > 0.55f) Color.White else MaterialTheme.colorScheme.onSurface,
        )
    }
}
