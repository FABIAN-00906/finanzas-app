package com.fabianmarin.finanzas.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.EmptyState
import com.fabianmarin.finanzas.ui.components.MonthSelector
import com.fabianmarin.finanzas.ui.components.SectionHeader
import com.fabianmarin.finanzas.ui.components.TransactionRow
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddTransaction: (TransactionType) -> Unit,
    onOpenTransaction: (Long) -> Unit,
    onSeeAllTransactions: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = AppViewModelProvider.Factory),
    budgetSummary: @Composable () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Hola 👋", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Tus finanzas", style = MaterialTheme.typography.titleLarge)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                    MonthSelector(state.month, viewModel::previousMonth, viewModel::nextMonth)
                }
            }
            item {
                BalanceCard(
                    balanceCents = state.balanceCents,
                    incomeCents = state.incomeCents,
                    expenseCents = state.expenseCents,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionButton(
                        label = "Ingreso",
                        icon = Icons.Filled.Add,
                        color = FinanzasTheme.colors.income,
                        onClick = { onAddTransaction(TransactionType.INCOME) },
                        modifier = Modifier.weight(1f),
                    )
                    QuickActionButton(
                        label = "Gasto",
                        icon = Icons.Filled.Remove,
                        color = FinanzasTheme.colors.expense,
                        onClick = { onAddTransaction(TransactionType.EXPENSE) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            item { budgetSummary() }
            if (state.topExpenses.isNotEmpty()) {
                item {
                    SectionHeader("Mayores gastos", modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp))
                }
                item {
                    TopExpensesCard(
                        totals = state.topExpenses,
                        totalExpenseCents = state.expenseCents,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item {
                SectionHeader(
                    title = "Movimientos recientes",
                    actionLabel = "Ver todos",
                    onAction = onSeeAllTransactions,
                    modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp),
                )
            }
            if (state.recent.isEmpty() && !state.isLoading) {
                item {
                    EmptyState(
                        icon = Icons.AutoMirrored.Filled.ReceiptLong,
                        title = "Aún no tienes movimientos",
                        message = "Registra tu primer ingreso o gasto con los botones de arriba.",
                    )
                }
            } else {
                items(state.recent, key = { it.id }) { transaction ->
                    TransactionRow(
                        transaction = transaction,
                        onClick = { onOpenTransaction(transaction.id) },
                        showDate = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun BalanceCard(
    balanceCents: Long,
    incomeCents: Long,
    expenseCents: Long,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(FinanzasTheme.colors.heroGradient))
                .padding(24.dp),
        ) {
            Text("Balance del mes", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(4.dp))
            Text(
                text = (if (balanceCents < 0) "-" else "") + MoneyFormatter.format(kotlin.math.abs(balanceCents)),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BalancePill("Ingresos", incomeCents, Icons.Filled.ArrowDownward, Modifier.weight(1f))
                BalancePill("Gastos", expenseCents, Icons.Filled.ArrowUpward, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BalancePill(label: String, cents: Long, icon: ImageVector, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .background(Color.White.copy(alpha = 0.14f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
            Text(
                MoneyFormatter.formatCompact(cents),
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(onClick = onClick, modifier = modifier.height(52.dp), shape = MaterialTheme.shapes.medium) {
        Icon(icon, contentDescription = null, tint = color)
        Spacer(Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
private fun TopExpensesCard(
    totals: List<CategoryTotal>,
    totalExpenseCents: Long,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            totals.forEach { total ->
                val share = if (totalExpenseCents > 0) total.totalCents.toFloat() / totalExpenseCents else 0f
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryAvatar(total.category, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row {
                            Text(total.category.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(MoneyFormatter.format(total.totalCents), style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { share },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = Color(total.category.color),
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round,
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                        )
                    }
                }
            }
        }
    }
}
