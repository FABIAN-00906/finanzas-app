package com.fabianmarin.finanzas.ui.work

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.domain.work.WorkMonthSummary
import com.fabianmarin.finanzas.domain.work.WorkYearSummary
import com.fabianmarin.finanzas.ui.components.AnimatedMoneyText
import com.fabianmarin.finanzas.ui.components.BarGroup
import com.fabianmarin.finanzas.ui.components.EmptyState
import com.fabianmarin.finanzas.ui.components.GroupedBarChart
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.enterAnimation
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.displayName
import com.fabianmarin.finanzas.util.shortName
import java.time.YearMonth

/** Resumen del año de "Mi trabajo": cuánto me hice mes a mes, el mejor mes y lo que falta. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkYearScreen(onBack: () -> Unit, viewModel: WorkYearViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resumen del año") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.isLoading) return@LazyColumn
            item {
                YearHeroCard(
                    state = state,
                    onPrevious = viewModel::previousYear,
                    onNext = viewModel::nextYear,
                    modifier = Modifier.enterAnimation(0),
                )
            }
            val summary = state.summary
            if (summary == null || summary.months.none { it.workedDays > 0 || it.projectedCents > 0 }) {
                item {
                    EmptyState(
                        icon = Icons.Filled.CalendarMonth,
                        title = "Nada en ${state.year}",
                        message = if (summary == null) {
                            "Configura Mi trabajo para ver aquí lo que te haces cada mes."
                        } else {
                            "Este año no tiene días trabajados ni por trabajar."
                        },
                        modifier = Modifier.enterAnimation(1),
                    )
                }
                return@LazyColumn
            }
            item {
                MonthsChartCard(
                    summary = summary,
                    selected = state.selectedMonth,
                    onSelect = viewModel::selectMonth,
                    modifier = Modifier.enterAnimation(1),
                )
            }
            item { HighlightsRow(summary, modifier = Modifier.enterAnimation(2)) }
            val visible = summary.months.filter { it.workedDays > 0 || it.projectedCents > 0 }.reversed()
            val biggest = visible.maxOf { it.earnedCents + it.projectedCents }
            items(visible, key = { it.month.monthValue }) { month ->
                MonthRow(
                    month = month,
                    biggestCents = biggest,
                    isSelected = month.month == state.selectedMonth,
                    onClick = { viewModel.selectMonth(month.month) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun YearHeroCard(state: WorkYearUiState, onPrevious: () -> Unit, onNext: () -> Unit, modifier: Modifier = Modifier) {
    val white = Color.White
    val summary = state.summary
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(FinanzasTheme.colors.heroGradient))
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) { Icon(Icons.Filled.ChevronLeft, contentDescription = "Año anterior", tint = white) }
            AnimatedContent(
                targetState = state.year,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn()) togetherWith fadeOut()
                },
                modifier = Modifier.weight(1f),
                label = "year",
            ) { year ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (state.isCurrentYear) "Este año" else "Año",
                        style = MaterialTheme.typography.labelMedium,
                        color = white.copy(alpha = 0.75f),
                    )
                    Text("$year", style = MaterialTheme.typography.titleMedium, color = white, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = onNext, enabled = state.canGoForward) {
                Icon(
                    Icons.Filled.ChevronRight,
                    contentDescription = "Año siguiente",
                    tint = white.copy(alpha = if (state.canGoForward) 1f else 0.3f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Te hiciste", style = MaterialTheme.typography.bodyMedium, color = white.copy(alpha = 0.85f))
        AnimatedMoneyText(
            cents = summary?.earnedCents ?: 0,
            format = MoneyFormatter::format,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
            color = white,
        )
        Text(
            daysText(summary?.workedDays ?: 0) + " trabajados",
            style = MaterialTheme.typography.labelLarge,
            color = white.copy(alpha = 0.8f),
        )
        if (summary != null && (summary.projectedCents > 0 || summary.paidCents > 0)) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (summary.projectedCents > 0) YearPill("Por ganar", summary.projectedCents, Modifier.weight(1f))
                if (summary.paidCents > 0) YearPill("Te pagaron", summary.paidCents, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun YearPill(label: String, cents: Long, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Color.White.copy(alpha = 0.14f))
            .padding(vertical = 8.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
        Text(MoneyFormatter.format(cents), style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

/** Gráfica de los 12 meses: lo ganado y lo que falta. Tocar un mes muestra su detalle. */
@Composable
private fun MonthsChartCard(summary: WorkYearSummary, selected: YearMonth?, onSelect: (YearMonth) -> Unit, modifier: Modifier = Modifier) {
    val earnedColor = FinanzasTheme.colors.income
    val projectedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Mes a mes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        GroupedBarChart(
            groups = summary.months.map {
                BarGroup(it.month.shortName().take(1), listOf(it.earnedCents.toFloat(), it.projectedCents.toFloat()))
            },
            colors = listOf(earnedColor, projectedColor),
            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
            gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            highlightIndex = selected?.let { it.monthValue - 1 } ?: -1,
            onGroupClick = { index -> onSelect(summary.months[index].month) },
            modifier = Modifier.fillMaxWidth().height(170.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(earnedColor, "Ganado")
            LegendDot(projectedColor, "Por ganar")
        }
        summary.months.firstOrNull { it.month == selected }?.let { month ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(month.month.displayName(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                DetailLine("Días trabajados", daysText(month.workedDays))
                DetailLine("Ganado", MoneyFormatter.format(month.earnedCents))
                if (month.projectedCents > 0) DetailLine("Por ganar", MoneyFormatter.format(month.projectedCents))
                DetailLine("Te pagaron", MoneyFormatter.format(month.paidCents))
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun HighlightsRow(summary: WorkYearSummary, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        val best = summary.bestMonth
        HighlightTile(
            icon = Icons.Filled.EmojiEvents,
            label = "Mejor mes",
            value = best?.month?.displayName()?.substringBefore(' ') ?: "—",
            detail = best?.let { MoneyFormatter.format(it.earnedCents) } ?: "Aún nada",
            tint = FinanzasTheme.colors.warning,
            modifier = Modifier.weight(1f),
        )
        HighlightTile(
            icon = Icons.Filled.Insights,
            label = "Promedio al mes",
            value = MoneyFormatter.formatCompact(summary.monthlyAverageCents),
            detail = "Meses trabajados",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun HighlightTile(icon: ImageVector, label: String, value: String, detail: String, tint: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MonthRow(
    month: WorkMonthSummary,
    biggestCents: Long,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val total = month.earnedCents + month.projectedCents
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(
                        alpha = 0.5f,
                    )
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
            )
            .bouncyClickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(month.month.displayName(), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    if (month.projectedCents >
                        0
                    ) {
                        "${daysText(month.workedDays)} · faltan ${MoneyFormatter.format(month.projectedCents)}"
                    } else {
                        daysText(month.workedDays)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                MoneyFormatter.format(month.earnedCents),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = FinanzasTheme.colors.income,
            )
        }
        LinearProgressIndicator(
            progress = { if (biggestCents > 0) (total.toFloat() / biggestCents).coerceIn(0f, 1f) else 0f },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            color = FinanzasTheme.colors.income,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            drawStopIndicator = {},
        )
    }
}
