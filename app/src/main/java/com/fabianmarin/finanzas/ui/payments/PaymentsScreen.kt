package com.fabianmarin.finanzas.ui.payments

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.domain.payments.DueStatus
import com.fabianmarin.finanzas.domain.payments.PaymentOccurrence
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.payments.ScheduleSummary
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.AnimatedMoneyText
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.EmptyState
import com.fabianmarin.finanzas.ui.components.SectionHeader
import com.fabianmarin.finanzas.ui.components.enterAnimation
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import kotlin.math.abs

/** Agenda de pagos: qué hay que pagar, cuándo y si la plata disponible alcanza. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentsScreen(
    viewModel: PaymentsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<PaymentForm?>(null) }
    var paying by remember { mutableStateOf<ScheduledPayment?>(null) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Agenda de pagos") },
                actions = {
                    IconButton(onClick = { editing = PaymentForm() }) {
                        Icon(Icons.Filled.Add, contentDescription = "Agendar pago")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        val summary = state.summary
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            if (summary != null) {
                item {
                    ScheduleSummaryCard(
                        summary = summary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).enterAnimation(0),
                    )
                }
                if (summary.occurrences.isEmpty()) {
                    item {
                        EmptyState(
                            icon = Icons.Filled.EventAvailable,
                            title = "No tienes pagos agendados",
                            message = "Agrega el arriendo, los servicios o cualquier cuota y te avisamos antes de que venzan.",
                        )
                    }
                } else {
                    summary.occurrences.groupBy { it.status }.toSortedMap().forEach { (status, occurrences) ->
                        item(key = status.name) {
                            SectionHeader(status.title(), modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp))
                        }
                        items(occurrences, key = { "${it.payment.id}-${it.date}" }) { occurrence ->
                            PaymentRow(
                                occurrence = occurrence,
                                onClick = { editing = PaymentForm.from(occurrence.payment) },
                                onPay = { paying = occurrence.payment },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }

    editing?.let { form ->
        PaymentSheet(
            initial = form,
            categories = categories,
            onDismiss = { editing = null },
            onSave = { id, name, amount, categoryId, date, recurrence ->
                viewModel.save(id, name, amount, categoryId, date, recurrence).also { saved -> if (saved) editing = null }
            },
            onDelete = { id ->
                viewModel.delete(id)
                editing = null
            },
        )
    }

    paying?.let { payment ->
        PayDialog(
            payment = payment,
            onDismiss = { paying = null },
            onConfirm = { registerExpense ->
                viewModel.markPaid(payment, registerExpense)
                paying = null
            },
        )
    }
}

private fun DueStatus.title(): String = when (this) {
    DueStatus.OVERDUE -> "Vencidos"
    DueStatus.TODAY -> "Hoy"
    DueStatus.THIS_WEEK -> "Esta semana"
    DueStatus.LATER -> "Más adelante"
}

/** Resumen superior: plata disponible frente a lo que hay que pagar. */
@Composable
fun ScheduleSummaryCard(summary: ScheduleSummary, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(FinanzasTheme.colors.heroGradient))
            .padding(20.dp),
    ) {
        Text("Plata disponible", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
        AnimatedMoneyText(
            cents = summary.availableCents,
            format = { (if (it < 0) "-" else "") + MoneyFormatter.format(abs(it)) },
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
        )
        Text(
            "Ingresos menos gastos registrados",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryPill("Por pagar", MoneyFormatter.format(summary.totalDueCents), Modifier.weight(1f))
            if (summary.shortfallCents > 0) {
                SummaryPill("Te faltan", MoneyFormatter.format(summary.shortfallCents), Modifier.weight(1f), highlight = true)
            } else {
                SummaryPill("Te sobran", MoneyFormatter.format(summary.leftoverCents), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryPill(label: String, value: String, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(if (highlight) Color.White else Color.White.copy(alpha = 0.14f))
            .padding(12.dp),
    ) {
        val content = if (highlight) FinanzasTheme.colors.expense else Color.White
        Text(label, style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.85f))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = content)
    }
}

@Composable
private fun PaymentRow(
    occurrence: PaymentOccurrence,
    onClick: () -> Unit,
    onPay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val payment = occurrence.payment
    val colors = FinanzasTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryAvatar(payment.category)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(payment.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            val recurrence = if (payment.recurrence == Recurrence.NONE) "" else " · ${payment.recurrence.label}"
            Text(
                occurrence.dueLabel() + recurrence,
                style = MaterialTheme.typography.bodySmall,
                color = if (occurrence.status == DueStatus.OVERDUE) colors.expense else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(MoneyFormatter.format(payment.amountCents), style = MaterialTheme.typography.titleSmall)
            Text(
                if (occurrence.isCovered) "Cubierto" else "Faltan ${MoneyFormatter.formatCompact(occurrence.shortfallCents)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (occurrence.isCovered) colors.income else colors.expense,
            )
        }
        if (occurrence.isNext) {
            IconButton(onClick = onPay) {
                Icon(Icons.Outlined.Circle, contentDescription = "Marcar ${payment.name} como pagado", tint = MaterialTheme.colorScheme.primary)
            }
        } else {
            // Fechas futuras de un pago recurrente: se pagan cuando llegue su turno.
            Spacer(Modifier.width(48.dp))
        }
    }
}

private fun PaymentOccurrence.dueLabel(): String = when {
    daysUntil < -1 -> "Venció hace ${-daysUntil} días"
    daysUntil == -1L -> "Venció ayer"
    daysUntil == 0L -> "Vence hoy"
    daysUntil == 1L -> "Vence mañana"
    daysUntil <= 7 -> "En $daysUntil días · ${date.friendlyName()}"
    else -> date.friendlyName().replaceFirstChar { it.uppercase() }
}

@Composable
private fun PayDialog(payment: ScheduledPayment, onDismiss: () -> Unit, onConfirm: (Boolean) -> Unit) {
    var registerExpense by remember { mutableStateOf(true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = FinanzasTheme.colors.income) },
        title = { Text("¿Ya pagaste ${payment.name}?") },
        text = {
            Column {
                Text(
                    if (payment.recurrence == Recurrence.NONE) {
                        "Se marcará como pagado."
                    } else {
                        "Pasará a su siguiente fecha (${payment.recurrence.label.lowercase()})."
                    },
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { registerExpense = !registerExpense },
                ) {
                    Checkbox(checked = registerExpense, onCheckedChange = { registerExpense = it })
                    Text("Registrar ${MoneyFormatter.format(payment.amountCents)} como gasto de hoy")
                }
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(registerExpense) }) { Text("Sí, pagado") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
