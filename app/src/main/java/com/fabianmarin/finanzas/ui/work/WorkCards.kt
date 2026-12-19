package com.fabianmarin.finanzas.ui.work

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.work.Holiday
import com.fabianmarin.finanzas.domain.work.WorkOutlook
import com.fabianmarin.finanzas.domain.work.WorkPayment
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.dayRangeLabel
import com.fabianmarin.finanzas.util.displayName
import com.fabianmarin.finanzas.util.friendlyName
import com.fabianmarin.finanzas.util.weekRangeLabel
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
private fun WorkCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) { content() }
}

@Composable
private fun CardTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = modifier)
}

/** Línea "concepto ........ valor". */
@Composable
private fun AmountLine(label: String, cents: Long, color: Color = MaterialTheme.colorScheme.onSurface, bold: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            MoneyFormatter.formatSignedIfNegative(cents),
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = color,
        )
    }
}

/** Festivos que caen en la semana elegida. */
@Composable
internal fun WeekHolidaysNote(holidays: List<Holiday>, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(FinanzasTheme.colors.warning.copy(alpha = 0.12f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        holidays.forEach { holiday ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Celebration,
                    contentDescription = null,
                    tint = FinanzasTheme.colors.warning,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    "${holiday.date.dayOfWeek.fullName()} ${holiday.date.dayOfMonth} es festivo (${holiday.name}). No lo cuento.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Estado del pago de la semana y botón "Me pagaron". */
@Composable
internal fun WeekPaymentCard(
    payment: WorkPayment?,
    canRegister: Boolean,
    onRegister: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        payment != null -> WorkCard(modifier) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = FinanzasTheme.colors.income,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Semana pagada", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${MoneyFormatter.format(payment.amountCents)} · ${payment.paidOn.friendlyName()}. Ya está en tus ingresos." +
                            if (payment.savedCents > 0) " Apartaste ${MoneyFormatter.format(payment.savedCents)} para tu meta 🐷" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onRemove) { Text("Quitar") }
            }
        }

        canRegister -> Button(
            onClick = onRegister,
            modifier = modifier.fillMaxWidth().height(52.dp).pressFeedback(),
            shape = MaterialTheme.shapes.large,
        ) {
            Icon(Icons.Filled.Payments, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("Me pagaron esta semana", style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Lo que se gana frente a lo que ya se gastó y lo que falta por pagar en el periodo (o en el ciclo del pago). */
@Composable
internal fun ExpensesCard(title: String, outlook: WorkOutlook, today: LocalDate, modifier: Modifier = Modifier) {
    val expenses = outlook.expenses
    WorkCard(modifier) {
        CardTitle(title)
        outlook.cycle?.let { cycle ->
            Text(
                "Del ${dayRangeLabel(cycle.start, cycle.end)}: lo que vence antes del próximo pago sale de este.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        AmountLine("Lo que ganas", outlook.period.totalCents, color = FinanzasTheme.colors.income)
        AmountLine("Ya gastaste", -expenses.spentCents, color = FinanzasTheme.colors.expense)
        if (expenses.upcoming.isNotEmpty()) {
            AmountLine(
                if (outlook.cycle != null) "🔒 Apartar para pagos" else "Por pagar",
                -expenses.upcomingCents,
                color = FinanzasTheme.colors.expense,
            )
            expenses.upcoming.take(MAX_UPCOMING).forEach { expense ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
                    CategoryAvatar(expense.category, size = 32.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(expense.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            expense.date.friendlyName(today).replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(MoneyFormatter.format(expense.amountCents), style = MaterialTheme.typography.labelLarge)
                }
            }
            val hidden = expenses.upcoming.size - MAX_UPCOMING
            if (hidden > 0) {
                Text(
                    "y ${if (hidden == 1) "1 pago más" else "$hidden pagos más"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 46.dp),
                )
            }
        }
        HorizontalDivider()
        val leftover = outlook.leftoverCents
        AmountLine(
            if (leftover >= 0) "Te quedaría" else "Te faltaría",
            leftover,
            color = if (leftover >= 0) FinanzasTheme.colors.income else FinanzasTheme.colors.expense,
            bold = true,
        )
    }
}

/** Proyección del mes con el detalle de cada semana. */
@Composable
internal fun MonthCard(state: WorkUiState, outlook: WorkOutlook, onOpenWeek: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val period = outlook.period
    val fraction by animateFloatAsState(
        if (period.totalCents > 0) period.earnedCents.toFloat() / period.totalCents else 0f,
        tween(900),
        label = "month",
    )
    WorkCard(modifier) {
        Column {
            Text(state.month.displayName(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text("Este mes vas a ganar", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                MoneyFormatter.format(period.totalCents),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
            color = FinanzasTheme.colors.income,
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Text(
            "Llevas ${MoneyFormatter.format(period.earnedCents)} · ${period.workedDays} de ${daysText(period.totalDays)}" +
                if (period.holidays.isNotEmpty()) " · ${festivosText(period.holidays.size)}" else "",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.monthPaidCents > 0) {
            Text(
                "Ya te pagaron ${MoneyFormatter.format(state.monthPaidCents)}",
                style = MaterialTheme.typography.labelMedium,
                color = FinanzasTheme.colors.income,
            )
        }
        HorizontalDivider()
        state.monthWeeks.forEach { week ->
            val selected = week.weekStart == state.weekStart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
                    .bouncyClickable { onOpenWeek(week.weekStart) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(week.weekStart.weekRangeLabel(), style = MaterialTheme.typography.bodyMedium)
                    Text(
                        daysText(week.period.totalDays),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (week.payment != null) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = "Pagada",
                        tint = FinanzasTheme.colors.income,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(MoneyFormatter.format(week.period.totalCents), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** Próximos festivos para planear la plata. */
@Composable
internal fun UpcomingHolidaysCard(holidays: List<Holiday>, today: LocalDate, modifier: Modifier = Modifier) {
    WorkCard(modifier) {
        CardTitle("Próximos festivos")
        holidays.forEach { holiday ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(FinanzasTheme.colors.warning.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        holiday.date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = FinanzasTheme.colors.warning,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(holiday.name, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        holiday.date.friendlyName(today).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    inDaysText(ChronoUnit.DAYS.between(today, holiday.date)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun festivosText(count: Int) = if (count == 1) "1 festivo" else "$count festivos"

private fun inDaysText(days: Long): String = when (days) {
    0L -> "Hoy"
    1L -> "Mañana"
    else -> "En $days días"
}

private const val MAX_UPCOMING = 4
