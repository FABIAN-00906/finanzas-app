package com.fabianmarin.finanzas.ui.work

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.domain.work.WorkOutlook
import com.fabianmarin.finanzas.ui.components.AnimatedMoneyText
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.enterAnimation
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.weekRangeLabel
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * "Mi trabajo": cuánto se gana por los días trabajados en la semana y en el mes,
 * sin contar festivos, con el sábado como opción, frente a los gastos del mismo periodo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkScreen(onBack: () -> Unit, onOpenYear: () -> Unit, viewModel: WorkViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val options by viewModel.setupOptions.collectAsStateWithLifecycle()
    var showSetup by rememberSaveable { mutableStateOf(false) }
    var showPayment by rememberSaveable { mutableStateOf(false) }
    var adjustingDate by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi trabajo") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    if (state.isConfigured) {
                        IconButton(onClick = onOpenYear) { Icon(Icons.Filled.Insights, contentDescription = "Resumen del año") }
                        IconButton(onClick = { showSetup = true }) { Icon(Icons.Filled.Tune, contentDescription = "Configurar mi trabajo") }
                    }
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
            if (!state.isConfigured) {
                item { SetupIntroCard(onSetup = { showSetup = true }, modifier = Modifier.enterAnimation(0)) }
                return@LazyColumn
            }
            val week = state.week ?: return@LazyColumn
            val settings = state.profile?.settings ?: return@LazyColumn

            item {
                WeekHeroCard(
                    weekStart = state.weekStart,
                    outlook = week,
                    isCurrentWeek = state.isCurrentWeek,
                    dailyRateCents = settings.dailyRateCents,
                    onPrevious = viewModel::previousWeek,
                    onNext = viewModel::nextWeek,
                    onToday = viewModel::goToCurrentWeek,
                    modifier = Modifier.enterAnimation(0),
                )
            }
            item {
                Column(Modifier.enterAnimation(1), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WeekDaysRow(
                        days = week.period.days,
                        onToggle = viewModel::toggleDay,
                        onAdjust = { day -> adjustingDate = day.date.toEpochDay() },
                    )
                    DaysLegend()
                    Text(
                        "Toca un día para marcar si trabajaste o no. Mantenlo presionado para medio día, horas extra o un bono.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            week.period.days
                .firstOrNull {
                    it.date.dayOfWeek == DayOfWeek.SATURDAY && it.isUnansweredOptional && !it.date.isBefore(state.today.minusDays(7))
                }
                ?.let { saturday ->
                    item(key = "saturday-${saturday.date}") {
                        OptionalDayPrompt(
                            day = saturday,
                            today = state.today,
                            dailyRateCents = settings.dailyRateCents,
                            onAnswer = { worked -> viewModel.answerDay(saturday, worked) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            if (week.period.holidays.isNotEmpty()) {
                item { WeekHolidaysNote(week.period.holidays, modifier = Modifier.enterAnimation(2)) }
            }
            item {
                WeekPaymentCard(
                    payment = state.weekPayment,
                    canRegister = state.canRegisterPayment,
                    onRegister = { showPayment = true },
                    onRemove = viewModel::removePayment,
                    modifier = Modifier.enterAnimation(2),
                )
            }
            item {
                ExpensesCard(title = "Gastos de esta semana", outlook = week, today = state.today, modifier = Modifier.enterAnimation(3))
            }
            state.monthOutlook?.let { month ->
                item {
                    MonthCard(
                        state = state,
                        outlook = month,
                        onOpenWeek = viewModel::openWeek,
                        modifier = Modifier.enterAnimation(4),
                    )
                }
                item { ExpensesCard(title = "Gastos del mes", outlook = month, today = state.today, modifier = Modifier.enterAnimation(5)) }
            }
            if (state.upcomingHolidays.isNotEmpty()) {
                item { UpcomingHolidaysCard(state.upcomingHolidays, today = state.today, modifier = Modifier.enterAnimation(6)) }
            }
            item { YearEntryCard(year = state.today.year, onOpen = onOpenYear, modifier = Modifier.enterAnimation(7)) }
        }
    }

    if (showSetup) {
        WorkSetupSheet(
            initial = state.profile,
            options = options,
            onDismiss = { showSetup = false },
            onSave = { rate, profile ->
                viewModel.saveProfile(rate, profile).also { saved -> if (saved) showSetup = false }
            },
        )
    }

    val adjusting = state.week?.period?.days?.firstOrNull { it.date.toEpochDay() == adjustingDate }
    val rate = state.profile?.settings?.dailyRateCents
    if (adjusting != null && rate != null) {
        val close = { adjustingDate = null }
        DayAdjustSheet(
            day = adjusting,
            dailyRateCents = rate,
            onDismiss = close,
            onSave = { amount, note -> viewModel.adjustDay(adjusting, amount, note).also { saved -> if (saved) close() } },
            onNotWorked = {
                viewModel.answerDay(adjusting, worked = false)
                close()
            },
            onReset = {
                viewModel.resetDay(adjusting)
                close()
            },
        )
    }

    val week = state.week
    if (showPayment && week != null) {
        PaymentDialog(
            weekStart = state.weekStart,
            suggestedCents = week.period.totalCents,
            onDismiss = { showPayment = false },
            onConfirm = { amount -> viewModel.registerPayment(amount).also { saved -> if (saved) showPayment = false } },
        )
    }
}

@Composable
private fun SetupIntroCard(onSetup: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(FinanzasTheme.colors.heroGradient))
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Filled.Work, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
        Text("¿Te pagan por día?", style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
        Text(
            "Dime cuánto te pagan y qué días trabajas. Yo te digo cuánto te haces cada semana y cuánto vas a ganar en el mes, " +
                "sin contar los festivos de Colombia. Los sábados los marcas tú cuando trabajes.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
        )
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = onSetup,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary),
        ) { Text("Configurar mi trabajo") }
    }
}

/** Tarjeta principal: semana elegida, cuánto se lleva y cuánto se va a hacer. */
@Composable
private fun WeekHeroCard(
    weekStart: LocalDate,
    outlook: WorkOutlook,
    isCurrentWeek: Boolean,
    dailyRateCents: Long,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val period = outlook.period
    val white = Color.White
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(FinanzasTheme.colors.heroGradient))
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious) { Icon(Icons.Filled.ChevronLeft, contentDescription = "Semana anterior", tint = white) }
            AnimatedContent(
                targetState = weekStart,
                transitionSpec = {
                    val forward = targetState.isAfter(initialState)
                    (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn()) togetherWith fadeOut()
                },
                modifier = Modifier.weight(1f),
                label = "week",
            ) { start ->
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        if (isCurrentWeek) "Esta semana" else "Semana",
                        style = MaterialTheme.typography.labelMedium,
                        color = white.copy(alpha = 0.75f),
                    )
                    Text(start.weekRangeLabel(), style = MaterialTheme.typography.titleMedium, color = white, fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = onNext) { Icon(Icons.Filled.ChevronRight, contentDescription = "Semana siguiente", tint = white) }
        }
        Column(Modifier.padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(6.dp))
            Text(
                if (period.projectedCents > 0) "Te vas a hacer" else "Te hiciste",
                style = MaterialTheme.typography.bodyMedium,
                color = white.copy(alpha = 0.85f),
            )
            AnimatedMoneyText(
                cents = period.totalCents,
                format = MoneyFormatter::format,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = white,
            )
            Text(
                "${daysText(period.totalDays)} × ${MoneyFormatter.format(dailyRateCents)}",
                style = MaterialTheme.typography.labelLarge,
                color = white.copy(alpha = 0.8f),
            )
            if (period.projectedCents > 0 && period.earnedCents > 0) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HeroPill("Llevas", period.earnedCents, Modifier.weight(1f))
                    HeroPill("Faltan", period.projectedCents, Modifier.weight(1f))
                }
            }
            if (!isCurrentWeek) {
                TextButton(onClick = onToday) { Text("Volver a esta semana", color = white) }
            } else {
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun HeroPill(label: String, cents: Long, modifier: Modifier = Modifier) {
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

internal fun daysText(count: Int): String = if (count == 1) "1 día" else "$count días"

/** Acceso al resumen del año desde el final de la pantalla. */
@Composable
private fun YearEntryCard(year: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
            .bouncyClickable(onClick = onOpen)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("Resumen de $year", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                "Cuánto te has hecho mes a mes y tu mejor mes",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
