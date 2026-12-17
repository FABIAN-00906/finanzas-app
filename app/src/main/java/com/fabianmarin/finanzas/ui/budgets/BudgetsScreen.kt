package com.fabianmarin.finanzas.ui.budgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.domain.budget.BudgetProgress
import com.fabianmarin.finanzas.domain.budget.BudgetStatus
import com.fabianmarin.finanzas.domain.budget.BudgetSummary
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.EmptyState
import com.fabianmarin.finanzas.ui.components.MonthSelector
import com.fabianmarin.finanzas.ui.components.ProgressRing
import com.fabianmarin.finanzas.ui.plan.PlanSection
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

/** Estado del formulario de presupuesto: nuevo (budgetId = null) o edición. */
private data class BudgetForm(
    val budgetId: Long? = null,
    val category: Category? = null,
    val amountText: String = "",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    viewModel: BudgetsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var form by remember { mutableStateOf<BudgetForm?>(null) }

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
                title = { Text("Presupuestos") },
                actions = {
                    IconButton(onClick = viewModel::copyFromPreviousMonth) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copiar presupuestos del mes anterior")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                    MonthSelector(state.month, viewModel::previousMonth, viewModel::nextMonth, viewModel::setMonth)
                }
            }
            item { PlanSection() }
            item { BudgetSummaryCard(state.summary, Modifier.padding(horizontal = 16.dp)) }
            if (state.availableCategories.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { form = BudgetForm() },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(52.dp),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Agregar presupuesto por categoría")
                    }
                }
            }
            if (state.items.isEmpty() && !state.isLoading) {
                item {
                    EmptyState(
                        icon = Icons.Filled.Savings,
                        title = "Planea tu mes",
                        message = "Define cuánto quieres gastar en cada categoría y te avisaremos cuando te acerques al límite.",
                    )
                }
            }
            items(state.items, key = { it.budgetId }) { item ->
                BudgetItemCard(
                    item = item,
                    onClick = {
                        form = BudgetForm(
                            budgetId = item.budgetId,
                            category = item.category,
                            amountText = MoneyFormatter.toEditableText(item.limitCents),
                        )
                    },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }

    form?.let { current ->
        BudgetFormSheet(
            form = current,
            availableCategories = state.availableCategories,
            onDismiss = { form = null },
            onSave = { category, amount ->
                if (viewModel.saveBudget(category.id, amount)) {
                    form = null
                    true
                } else {
                    false
                }
            },
            onDelete = { id ->
                viewModel.deleteBudget(id)
                form = null
            },
        )
    }
}

@Composable
fun statusColor(status: BudgetStatus): Color = when (status) {
    BudgetStatus.ON_TRACK -> FinanzasTheme.colors.income
    BudgetStatus.WARNING -> FinanzasTheme.colors.warning
    BudgetStatus.EXCEEDED -> FinanzasTheme.colors.expense
}

@Composable
private fun BudgetSummaryCard(summary: BudgetSummary, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val ringColor = when {
                    summary.ratio > 1f -> FinanzasTheme.colors.expense
                    summary.ratio >= 0.8f -> FinanzasTheme.colors.warning
                    else -> MaterialTheme.colorScheme.primary
                }
                ProgressRing(
                    progress = summary.ratio,
                    color = ringColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    size = 104.dp,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${(summary.ratio * 100).roundToInt()}%", style = MaterialTheme.typography.titleLarge)
                        Text("usado", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.width(20.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Gastado", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(MoneyFormatter.format(summary.spentInBudgetsCents), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "de ${MoneyFormatter.format(summary.budgetedCents)} presupuestado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth()) {
                SummaryValue("Ingresos", summary.incomeCents, FinanzasTheme.colors.income, Modifier.weight(1f))
                SummaryValue(
                    "Sin asignar",
                    summary.unassignedCents,
                    if (summary.unassignedCents >= 0) MaterialTheme.colorScheme.onSurface else FinanzasTheme.colors.expense,
                    Modifier.weight(1f),
                )
                SummaryValue(
                    "Disponible",
                    summary.availableCents,
                    if (summary.availableCents >= 0) FinanzasTheme.colors.income else FinanzasTheme.colors.expense,
                    Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SummaryValue(label: String, cents: Long, color: Color, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(MoneyFormatter.formatCompact(cents), style = MaterialTheme.typography.titleSmall, color = color)
    }
}

@Composable
fun BudgetItemCard(item: BudgetProgress, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = statusColor(item.status)
    Card(
        modifier = modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryAvatar(item.category, size = 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.category.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${MoneyFormatter.format(item.spentCents)} de ${MoneyFormatter.format(item.limitCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                StatusBadge(item.status, color)
            }
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { item.ratio.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = color,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (item.remainingCents >= 0) {
                    "Te quedan ${MoneyFormatter.format(item.remainingCents)}"
                } else {
                    "Excedido por ${MoneyFormatter.format(abs(item.remainingCents))}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (item.remainingCents >= 0) MaterialTheme.colorScheme.onSurfaceVariant else color,
            )
        }
    }
}

@Composable
private fun StatusBadge(status: BudgetStatus, color: Color) {
    val label = when (status) {
        BudgetStatus.ON_TRACK -> "En orden"
        BudgetStatus.WARNING -> "Cuidado"
        BudgetStatus.EXCEEDED -> "Excedido"
    }
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BudgetFormSheet(
    form: BudgetForm,
    availableCategories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Category, String) -> Boolean,
    onDelete: (Long) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var category by remember(form) { mutableStateOf(form.category) }
    var amount by remember(form) { mutableStateOf(form.amountText) }
    var error by remember(form) { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                if (form.budgetId == null) "Nuevo presupuesto" else "Editar presupuesto",
                style = MaterialTheme.typography.titleLarge,
            )
            if (form.budgetId == null) {
                Text("Categoría", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableCategories.forEach { option ->
                        FilterChip(
                            selected = category?.id == option.id,
                            onClick = {
                                category = option
                                error = null
                            },
                            label = { Text(option.name) },
                            leadingIcon = { CategoryAvatar(option, size = 24.dp) },
                        )
                    }
                }
            } else {
                category?.let { selected ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryAvatar(selected)
                        Spacer(Modifier.width(12.dp))
                        Text(selected.name, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            OutlinedTextField(
                value = amount,
                onValueChange = { text ->
                    amount = text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Límite mensual") },
                prefix = { Text("$ ") },
                singleLine = true,
                isError = error != null,
                supportingText = {
                    Text(error ?: MoneyFormatter.parseToCents(amount)?.let(MoneyFormatter::format).orEmpty())
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.medium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (form.budgetId != null) {
                    OutlinedButton(
                        onClick = { onDelete(form.budgetId) },
                        modifier = Modifier.weight(1f).height(52.dp),
                    ) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                }
                Button(
                    onClick = {
                        val selected = category
                        error = when {
                            selected == null -> "Selecciona una categoría"
                            !onSave(selected, amount) -> "Ingresa un monto válido"
                            else -> null
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                ) { Text("Guardar") }
            }
        }
    }
}
