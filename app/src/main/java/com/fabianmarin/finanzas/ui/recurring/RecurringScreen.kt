package com.fabianmarin.finanzas.ui.recurring

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.recurring.RecurringTransaction
import com.fabianmarin.finanzas.ui.components.AccountChips
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.CategoryIcons
import com.fabianmarin.finanzas.ui.components.EmptyState
import com.fabianmarin.finanzas.ui.components.LocalDatePickerDialog
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.ui.components.rememberFullSheetState
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import java.time.LocalDate

/** Movimientos fijos: salario, arriendo o suscripciones que se registran solos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(onBack: () -> Unit, viewModel: RecurringViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val expenseCategories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val incomeCategories by viewModel.incomeCategories.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<RecurringTransaction?>(null) }
    var creating by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Movimientos fijos") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    IconButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, contentDescription = "Nuevo movimiento fijo") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(bottom = 32.dp)) {
            if (items.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.EventRepeat,
                        title = "Sin movimientos fijos",
                        message = "Agrega tu salario, el arriendo o Netflix y Rendi los registra solos cada mes o cada semana.",
                    )
                }
            }
            items(items, key = { it.id }) { item ->
                RecurringRow(
                    item = item,
                    onClick = { editing = item },
                    onActiveChange = { viewModel.setActive(item, it) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    if (creating || editing != null) {
        RecurringSheet(
            initial = editing,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            accounts = accounts,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { name, amount, type, categoryId, accountId, recurrence, start ->
                viewModel.save(editing?.id, name, amount, type, categoryId, accountId, recurrence, start).also { saved ->
                    if (saved) {
                        creating = false
                        editing = null
                    }
                }
            },
            onDelete = { item ->
                viewModel.delete(item)
                editing = null
            },
        )
    }
}

@Composable
private fun RecurringRow(
    item: RecurringTransaction,
    onClick: () -> Unit,
    onActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isIncome = item.type == TransactionType.INCOME
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(if (item.active) 1f else 0.5f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryAvatar(item.category)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                if (item.active) "${item.recurrence.label} · próximo ${item.nextDate.friendlyName()}" else "En pausa",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            MoneyFormatter.formatSigned(item.amountCents, positive = isIncome),
            style = MaterialTheme.typography.titleSmall,
            color = if (isIncome) FinanzasTheme.colors.income else FinanzasTheme.colors.expense,
        )
        Spacer(Modifier.width(8.dp))
        Switch(checked = item.active, onCheckedChange = onActiveChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RecurringSheet(
    initial: RecurringTransaction?,
    expenseCategories: List<Category>,
    incomeCategories: List<Category>,
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onSave: (String, String, TransactionType, Long?, Long?, Recurrence, LocalDate) -> Boolean,
    onDelete: (RecurringTransaction) -> Unit,
) {
    var type by remember { mutableStateOf(initial?.type ?: TransactionType.EXPENSE) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var amount by remember { mutableStateOf(initial?.amountCents?.let(MoneyFormatter::toEditableText).orEmpty()) }
    var categoryId by remember { mutableStateOf(initial?.category?.id) }
    var accountId by remember { mutableStateOf(initial?.accountId) }
    var recurrence by remember { mutableStateOf(initial?.recurrence ?: Recurrence.MONTHLY) }
    var startDate by remember { mutableStateOf(initial?.nextDate ?: LocalDate.now()) }
    var error by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    val categories = if (type == TransactionType.EXPENSE) expenseCategories else incomeCategories
    val selectedCategory = categoryId?.takeIf { id -> categories.any { it.id == id } } ?: categories.firstOrNull()?.id

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberFullSheetState()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(if (initial == null) "Nuevo movimiento fijo" else "Editar movimiento fijo", style = MaterialTheme.typography.titleLarge)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(TransactionType.EXPENSE to "Gasto", TransactionType.INCOME to "Ingreso").forEachIndexed { index, (option, label) ->
                    SegmentedButton(
                        selected = type == option,
                        onClick = { type = option },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                    ) { Text(label) }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nombre") },
                placeholder = { Text(if (type == TransactionType.INCOME) "Ej: Salario" else "Ej: Netflix") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            OutlinedTextField(
                value = amount,
                onValueChange = { text ->
                    amount = text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Valor") },
                prefix = { Text("$ ") },
                isError = error,
                supportingText = {
                    val preview = MoneyFormatter.parseToCents(amount)?.let(MoneyFormatter::format).orEmpty()
                    Text(if (error) "Ingresa un valor válido" else preview)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.large,
            )
            Text("¿Cada cuánto?", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Recurrence.MONTHLY, Recurrence.WEEKLY).forEach { option ->
                    FilterChip(selected = recurrence == option, onClick = { recurrence = option }, label = { Text(option.label) })
                }
            }
            OutlinedCard(onClick = { pickDate = true }, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Próxima vez",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(startDate.friendlyName().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Text("Categoría", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category.id,
                        onClick = { categoryId = category.id },
                        label = { Text(category.name) },
                        leadingIcon = {
                            Icon(CategoryIcons.forKey(category.iconKey), contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                    )
                }
            }
            if (accounts.size > 1) {
                Text("Cuenta", style = MaterialTheme.typography.titleSmall)
                AccountChips(accounts, accountId, onSelect = { accountId = it })
            }
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                initial?.let { item ->
                    OutlinedButton(onClick = { onDelete(item) }, modifier = Modifier.weight(1f).height(52.dp).pressFeedback()) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        if (!onSave(name, amount, type, selectedCategory, accountId, recurrence, startDate)) error = true
                    },
                    modifier = Modifier.weight(1f).height(52.dp).pressFeedback(),
                ) { Text("Guardar") }
            }
        }
    }

    if (pickDate) {
        LocalDatePickerDialog(initialDate = startDate, onDismiss = { pickDate = false }, onDateSelected = { startDate = it })
    }
}
