package com.fabianmarin.finanzas.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.summary.ReservedExpense
import com.fabianmarin.finanzas.domain.summary.WeekBalance
import com.fabianmarin.finanzas.ui.components.AnimatedMoneyText
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.dayRangeLabel
import com.fabianmarin.finanzas.util.shortDate

/** Balance de la semana en curso: lo que quedó de antes, lo que entró, lo gastado y lo agendado. */
@Composable
internal fun WeekBalanceCard(week: WeekBalance, modifier: Modifier = Modifier) {
    val leftover = week.leftoverCents
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(
                "Balance de la semana",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Text(
                dayRangeLabel(week.cycle.start, week.cycle.end),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            if (leftover >= 0) "Te queda libre" else "Te falta",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        AnimatedMoneyText(
            cents = leftover,
            format = MoneyFormatter::formatSignedIfNegative,
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
            color = if (leftover >= 0) FinanzasTheme.colors.income else FinanzasTheme.colors.expense,
        )
        HorizontalDivider()
        if (week.carriedOverCents != 0L) {
            WeekLine(
                if (week.carriedOverCents > 0) "Te sobró de antes" else "Venías debiendo",
                week.carriedOverCents,
                if (week.carriedOverCents > 0) FinanzasTheme.colors.income else FinanzasTheme.colors.expense,
            )
        }
        WeekLine("Te entró esta semana", week.incomeCents, FinanzasTheme.colors.income)
        WeekLine("Gastaste", -week.spentCents, FinanzasTheme.colors.expense)
        if (week.reserved.isNotEmpty()) {
            WeekLine("🔒 Apartar para pagos", -week.reservedCents, FinanzasTheme.colors.expense)
            week.reserved.take(MAX_RESERVED).forEach { ReservedRow(it) }
            val hidden = week.reserved.size - MAX_RESERVED
            if (hidden > 0) {
                Text(
                    "y ${if (hidden == 1) "1 pago más" else "$hidden pagos más"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WeekLine(label: String, cents: Long, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            MoneyFormatter.formatSignedIfNegative(cents),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = color,
        )
    }
}

/** Un gasto que viene: cuándo vence y cuánto se aparta de este pago (el resto sale de los siguientes). */
@Composable
private fun ReservedRow(item: ReservedExpense) {
    val expense = item.expense
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
        CategoryAvatar(expense.category, size = 30.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(expense.name, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (item.laterCents > 0) {
                    "Vence ${shortDate(expense.date)} · de ${MoneyFormatter.format(expense.amountCents)}, el resto con los próximos pagos"
                } else {
                    "Vence ${shortDate(expense.date)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(MoneyFormatter.format(item.thisWeekCents), style = MaterialTheme.typography.labelLarge)
    }
}

private const val MAX_RESERVED = 4

