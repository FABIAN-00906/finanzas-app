package com.fabianmarin.finanzas.ui.debts

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.domain.debts.Debt
import com.fabianmarin.finanzas.domain.debts.DebtCalculator
import com.fabianmarin.finanzas.domain.debts.DebtDirection
import com.fabianmarin.finanzas.domain.debts.DebtStatus
import com.fabianmarin.finanzas.domain.debts.DebtSummary
import com.fabianmarin.finanzas.ui.components.EmptyState
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.enterAnimation
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Me deben y debo: plata prestada o fiada, con abonos y cuánto falta. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(onBack: () -> Unit, viewModel: DebtsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    var creating by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    val open = state.debts.firstOrNull { it.id == openId }
    val editing = state.debts.firstOrNull { it.id == editingId }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Me deben y debo") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    IconButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, contentDescription = "Nueva deuda") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.isLoading) return@LazyColumn
            if (state.debts.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Handshake,
                        title = "Nadie te debe y no debes nada",
                        message = "Anota lo que prestas o lo que te fían y ve registrando los abonos hasta saldarlo.",
                    )
                }
                return@LazyColumn
            }
            item { DebtSummaryCard(state.summary, modifier = Modifier.enterAnimation(0)) }
            item {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().enterAnimation(1)) {
                    val options = listOf(null to "Todas") + DebtDirection.entries.map { it to it.label }
                    options.forEachIndexed { index, (direction, label) ->
                        SegmentedButton(
                            selected = state.filter == direction,
                            onClick = { viewModel.setFilter(direction) },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size),
                        ) { Text(label) }
                    }
                }
            }
            items(state.visible, key = { it.id }) { debt ->
                DebtCard(
                    debt = debt,
                    today = state.today,
                    onClick = {
                        openId = debt.id
                        viewModel.select(debt.id)
                    },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    open?.let { debt ->
        DebtDetailSheet(
            debt = debt,
            status = DebtCalculator.status(debt, state.today),
            payments = payments,
            onDismiss = {
                openId = null
                viewModel.select(null)
            },
            onEdit = { editingId = debt.id },
            onPay = { amount, onResult -> viewModel.pay(debt, amount, onResult) },
            onSettle = { viewModel.settle(debt) },
            onDeletePayment = viewModel::deletePayment,
        )
    }

    if (creating || editing != null) {
        DebtSheet(
            initial = editing,
            defaultDirection = state.filter ?: DebtDirection.OWED_TO_ME,
            onDismiss = {
                creating = false
                editingId = null
            },
            onSave = { person, direction, amount, due, note ->
                viewModel.save(editing?.id, person, direction, amount, due, note).also { saved ->
                    if (saved) {
                        creating = false
                        editingId = null
                    }
                }
            },
            onDelete = { debt ->
                viewModel.delete(debt)
                editingId = null
                openId = null
            },
        )
    }
}

@Composable
private fun DebtSummaryCard(summary: DebtSummary, modifier: Modifier = Modifier) {
    val white = Color.White
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(FinanzasTheme.colors.heroGradient))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SummaryColumn("Me deben", summary.owedToMeCents, Modifier.weight(1f))
            SummaryColumn("Debo", summary.iOweCents, Modifier.weight(1f))
        }
        Text(
            when {
                summary.netCents > 0 -> "Si todos te pagan y pagas lo tuyo, te quedan ${MoneyFormatter.format(summary.netCents)} a favor."
                summary.netCents < 0 -> "Debes ${MoneyFormatter.format(-summary.netCents)} más de lo que te deben."
                summary.pendingCount == 0 -> "Todo está saldado. ¡Bien!"
                else -> "Lo que te deben y lo que debes está parejo."
            },
            style = MaterialTheme.typography.labelMedium,
            color = white.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun SummaryColumn(label: String, cents: Long, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f))
        Text(
            MoneyFormatter.format(cents),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun directionColor(direction: DebtDirection): Color =
    if (direction == DebtDirection.OWED_TO_ME) FinanzasTheme.colors.income else FinanzasTheme.colors.expense

@Composable
internal fun PersonAvatar(debt: Debt, size: Dp = 44.dp) {
    val color = directionColor(debt.direction)
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            debt.person.trim().take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

@Composable
private fun DebtCard(debt: Debt, today: LocalDate, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = directionColor(debt.direction)
    val fraction by animateFloatAsState(debt.fraction, tween(900), label = "debt")
    Column(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PersonAvatar(debt)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(debt.person, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    debt.direction.label + debt.note.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    MoneyFormatter.format(debt.remainingCents),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (debt.isSettled) MaterialTheme.colorScheme.onSurfaceVariant else color,
                )
                Text(
                    "de ${MoneyFormatter.format(debt.amountCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = color,
            trackColor = color.copy(alpha = 0.15f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Spacer(Modifier.height(10.dp))
        DebtStatusLine(debt, DebtCalculator.status(debt, today), today)
    }
}

@Composable
internal fun DebtStatusLine(debt: Debt, status: DebtStatus, today: LocalDate) {
    val due = debt.dueDate
    val (dot, text) = when (status) {
        DebtStatus.SETTLED -> FinanzasTheme.colors.income to "Saldada ✓"
        DebtStatus.OVERDUE -> FinanzasTheme.colors.expense to "Vencida desde ${due?.friendlyName(today)?.lowercase().orEmpty()}"
        DebtStatus.DUE_SOON -> FinanzasTheme.colors.warning to dueText(debt.direction, due, today)
        DebtStatus.PENDING -> MaterialTheme.colorScheme.primary to dueText(debt.direction, due, today)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dot))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun dueText(direction: DebtDirection, due: LocalDate?, today: LocalDate): String {
    if (due == null) return "Sin fecha para pagar"
    val who = if (direction == DebtDirection.OWED_TO_ME) "Te pagan" else "Pagas"
    return when (val days = ChronoUnit.DAYS.between(today, due)) {
        0L -> "$who hoy"
        1L -> "$who mañana"
        else -> "$who en $days días"
    }
}
