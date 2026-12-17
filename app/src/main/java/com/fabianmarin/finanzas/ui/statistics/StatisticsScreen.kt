package com.fabianmarin.finanzas.ui.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.statistics.CategorySlice
import com.fabianmarin.finanzas.domain.statistics.Statistics
import com.fabianmarin.finanzas.ui.components.BarGroup
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.DonutChart
import com.fabianmarin.finanzas.ui.components.DonutSegment
import com.fabianmarin.finanzas.ui.components.EmptyState
import com.fabianmarin.finanzas.ui.components.GroupedBarChart
import com.fabianmarin.finanzas.ui.components.MonthSelector
import com.fabianmarin.finanzas.ui.components.SectionHeader
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.displayName
import com.fabianmarin.finanzas.util.shortName
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(viewModel: StatisticsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = { Text("Estadísticas") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    MonthSelector(state.month, viewModel::previousMonth, viewModel::nextMonth, viewModel::setMonth)
                }
            }
            val stats = state.statistics ?: return@LazyColumn
            item { KpiGrid(stats) }
            item {
                SectionHeader("Distribución por categoría", modifier = Modifier.padding(top = 8.dp))
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.sliceType == TransactionType.EXPENSE,
                        onClick = { viewModel.setSliceType(TransactionType.EXPENSE) },
                        label = { Text("Gastos") },
                    )
                    FilterChip(
                        selected = state.sliceType == TransactionType.INCOME,
                        onClick = { viewModel.setSliceType(TransactionType.INCOME) },
                        label = { Text("Ingresos") },
                    )
                }
            }
            item { DistributionCard(stats.slices, state.sliceType) }
            state.calendar?.let { calendar ->
                item { SectionHeader("Calendario de gastos", modifier = Modifier.padding(top = 8.dp)) }
                item { SpendingCalendarCard(calendar) }
            }
            item { SectionHeader("Últimos 6 meses", modifier = Modifier.padding(top = 8.dp)) }
            item { HistoryCard(stats) }
        }
    }
}

@Composable
private fun KpiGrid(stats: Statistics) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard(
                title = "Ahorro del mes",
                value = (if (stats.savingsCents < 0) "-" else "") + MoneyFormatter.formatCompact(kotlin.math.abs(stats.savingsCents)),
                caption = "${(stats.savingsRate * 100).roundToInt()}% de tus ingresos",
                icon = Icons.Filled.Savings,
                color = if (stats.savingsCents >= 0) FinanzasTheme.colors.income else FinanzasTheme.colors.expense,
                modifier = Modifier.weight(1f),
            )
            KpiCard(
                title = "Promedio diario",
                value = MoneyFormatter.formatCompact(stats.dailyAverageExpenseCents),
                caption = "en gastos",
                icon = Icons.Filled.CalendarToday,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KpiCard(
                title = "Mayor gasto",
                value = stats.largestExpense?.let { MoneyFormatter.formatCompact(it.amountCents) } ?: "—",
                caption = stats.largestExpense?.let { it.note.ifBlank { it.category.name } } ?: "Sin gastos",
                icon = Icons.Filled.LocalFireDepartment,
                color = FinanzasTheme.colors.expense,
                modifier = Modifier.weight(1f),
            )
            KpiCard(
                title = "Movimientos",
                value = stats.transactionCount.toString(),
                caption = "registrados este mes",
                icon = Icons.Filled.Insights,
                color = FinanzasTheme.colors.warning,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun KpiCard(title: String, value: String, caption: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DistributionCard(slices: List<CategorySlice>, type: TransactionType) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        if (slices.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Insights,
                title = "Sin datos este mes",
                message = if (type == TransactionType.EXPENSE) {
                    "Registra gastos para ver en qué se va tu dinero."
                } else {
                    "Registra ingresos para ver de dónde viene tu dinero."
                },
            )
            return@Card
        }
        // Al cambiar de mes o de tipo se quita la selección.
        var selected by remember(slices) { mutableStateOf<Int?>(null) }
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val total = slices.sumOf { it.totalCents }
            val selectedSlice = selected?.let(slices::getOrNull)
            DonutChart(
                segments = slices.map { DonutSegment(it.totalCents.toFloat(), Color(it.category.color)) },
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                selectedIndex = selected,
                onSegmentClick = { index -> selected = if (index == selected) null else index },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(110.dp)) {
                    Text(
                        selectedSlice?.category?.name ?: "Total",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        MoneyFormatter.formatCompact(selectedSlice?.totalCents ?: total),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    selectedSlice?.let {
                        Text(
                            "${(it.share * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(it.category.color),
                        )
                    }
                }
            }
            Text(
                "Toca el gráfico o una categoría para ver el detalle",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Spacer(Modifier.height(20.dp))
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                slices.forEachIndexed { index, slice ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { selected = if (index == selected) null else index }
                            .alpha(if (selected == null || selected == index) 1f else 0.45f),
                    ) {
                        CategoryAvatar(slice.category, size = 32.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(slice.category.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            "${(slice.share * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 12.dp),
                        )
                        Text(MoneyFormatter.format(slice.totalCents), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryCard(stats: Statistics) {
    val incomeColor = FinanzasTheme.colors.income
    val expenseColor = FinanzasTheme.colors.expense
    var selected by remember(stats.history) { mutableIntStateOf(stats.history.lastIndex) }
    val month = stats.history.getOrNull(selected)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot("Ingresos", incomeColor)
                LegendDot("Gastos", expenseColor)
            }
            month?.let {
                Spacer(Modifier.height(12.dp))
                Text(it.month.displayName(), style = MaterialTheme.typography.titleSmall)
                Text(
                    "Entró ${MoneyFormatter.format(it.incomeCents)} · salió ${MoneyFormatter.format(it.expenseCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
            GroupedBarChart(
                groups = stats.history.map {
                    BarGroup(it.month.shortName(), listOf(it.incomeCents.toFloat(), it.expenseCents.toFloat()))
                },
                colors = listOf(incomeColor, expenseColor),
                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                gridColor = MaterialTheme.colorScheme.outlineVariant,
                highlightIndex = selected,
                onGroupClick = { selected = it },
                modifier = Modifier.fillMaxWidth().height(180.dp),
            )
            Spacer(Modifier.height(16.dp))
            val totalIncome = stats.history.sumOf { it.incomeCents }
            val totalExpense = stats.history.sumOf { it.expenseCents }
            Row {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Ingreso promedio",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        MoneyFormatter.formatCompact(totalIncome / stats.history.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = incomeColor,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text("Gasto promedio", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        MoneyFormatter.formatCompact(totalExpense / stats.history.size),
                        style = MaterialTheme.typography.titleSmall,
                        color = expenseColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
