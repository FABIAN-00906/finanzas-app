package com.fabianmarin.finanzas.ui.goals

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
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.domain.goals.GoalStatus
import com.fabianmarin.finanzas.domain.goals.SavingsGoal
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.AnimatedMoneyText
import com.fabianmarin.finanzas.ui.components.CategoryIcons
import com.fabianmarin.finanzas.ui.components.EmptyState
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.enterAnimation
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import kotlinx.coroutines.launch

/** Metas de ahorro: cuánto llevas, cuánto falta y cuánto apartar cada mes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    onBack: () -> Unit,
    viewModel: GoalsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val contributions by viewModel.contributions.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<SavingsGoal?>(null) }
    var creating by remember { mutableStateOf(false) }
    var openGoalId by remember { mutableStateOf<Long?>(null) }
    val openGoal = state.goals.firstOrNull { it.goal.id == openGoalId }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Metas de ahorro") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    IconButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, contentDescription = "Nueva meta") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.goals.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Savings,
                        title = "Sin metas todavía",
                        message = "Crea una meta para el viaje, el celular o tu colchón y ve apartando plata poco a poco.",
                    )
                }
            } else {
                item { SavedSummaryCard(state.totalSavedCents, state.totalTargetCents, state.goals.size) }
            }
            items(state.goals, key = { it.goal.id }) { item ->
                GoalCard(
                    item = item,
                    onClick = {
                        openGoalId = item.goal.id
                        viewModel.select(item.goal.id)
                    },
                    modifier = Modifier.animateItem().enterAnimation(state.goals.indexOf(item)),
                )
            }
        }
    }

    openGoal?.let { item ->
        GoalDetailSheet(
            item = item,
            contributions = contributions,
            onDismiss = {
                openGoalId = null
                viewModel.select(null)
            },
            onEdit = { editing = item.goal },
            onMove = { amount, withdraw, onResult -> viewModel.move(item.goal, amount, withdraw, onResult) },
            onDeleteContribution = { contribution ->
                viewModel.deleteContribution(contribution) {
                    scope.launch { snackbar.showSnackbar("No se puede borrar: esa plata ya se retiró de la meta") }
                }
            },
        )
    }

    if (creating || editing != null) {
        GoalSheet(
            initial = editing,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { name, iconKey, color, target, deadline ->
                viewModel.save(editing?.id, name, iconKey, color, target, deadline).also { saved ->
                    if (saved) {
                        creating = false
                        editing = null
                    }
                }
            },
            onDelete = { goal ->
                viewModel.delete(goal)
                editing = null
                openGoalId = null
            },
        )
    }
}

@Composable
private fun SavedSummaryCard(savedCents: Long, targetCents: Long, goalCount: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(FinanzasTheme.colors.heroGradient))
            .padding(20.dp),
    ) {
        Text("Llevas ahorrado", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
        AnimatedMoneyText(
            cents = savedCents,
            format = MoneyFormatter::format,
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
        )
        Text(
            "De ${MoneyFormatter.format(targetCents)} en ${if (goalCount == 1) "1 meta" else "$goalCount metas"}",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun GoalCard(item: GoalItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val goal = item.goal
    val progress = item.progress
    val color = Color(goal.color)
    val fraction by animateFloatAsState(progress.fraction, tween(900), label = "goal")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(onClick = onClick)
            .clip(MaterialTheme.shapes.extraLarge)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GoalAvatar(goal)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(goal.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${MoneyFormatter.format(goal.savedCents.coerceAtLeast(0))} de ${MoneyFormatter.format(goal.targetCents)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("${(progress.fraction * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = color)
        }
        Spacer(Modifier.height(12.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(10.dp).clip(CircleShape),
            color = color,
            trackColor = color.copy(alpha = 0.15f),
            strokeCap = StrokeCap.Round,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
        Spacer(Modifier.height(10.dp))
        StatusLine(item)
    }
}

/** Una línea que dice cómo va la meta y qué hacer. */
@Composable
internal fun StatusLine(item: GoalItem) {
    val progress = item.progress
    val (dotColor, text) = when (progress.status) {
        GoalStatus.COMPLETED -> FinanzasTheme.colors.income to "¡Meta cumplida!"
        GoalStatus.ON_TRACK -> FinanzasTheme.colors.income to "Vas a tiempo · aparta ${monthlyText(item)}"
        GoalStatus.BEHIND -> FinanzasTheme.colors.warning to "Vas atrasado · aparta ${monthlyText(item)}"
        GoalStatus.OVERDUE -> FinanzasTheme.colors.expense to "La fecha pasó · faltan ${MoneyFormatter.format(progress.remainingCents)}"
        GoalStatus.NO_DEADLINE -> MaterialTheme.colorScheme.primary to "Faltan ${MoneyFormatter.format(progress.remainingCents)}"
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun monthlyText(item: GoalItem): String {
    val monthly = MoneyFormatter.format(item.progress.monthlySuggestionCents ?: 0)
    return if (item.progress.monthsLeft == 1L) "$monthly este mes" else "$monthly al mes"
}

@Composable
internal fun GoalAvatar(goal: SavingsGoal, size: Dp = 44.dp) {
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(Color(goal.color).copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(CategoryIcons.forKey(goal.iconKey), contentDescription = null, tint = Color(goal.color), modifier = Modifier.size(size * 0.5f))
    }
}
