package com.fabianmarin.finanzas.ui.work

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.work.DayPreset
import com.fabianmarin.finanzas.domain.work.WorkDay
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.domain.work.WorkSettings
import com.fabianmarin.finanzas.ui.components.AccountChips
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.ui.components.rememberFullSheetState
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.weekRangeLabel
import java.time.DayOfWeek
import java.time.LocalDate

/** Campo de dinero con el valor formateado debajo. */
@Composable
private fun MoneyField(value: String, onValueChange: (String) -> Unit, label: String, isError: Boolean, errorText: String) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onValueChange(text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        prefix = { Text("$ ") },
        isError = isError,
        supportingText = {
            Text(if (isError) errorText else MoneyFormatter.parseToCents(value)?.let(MoneyFormatter::format).orEmpty())
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = MaterialTheme.shapes.large,
    )
}

/** Configuración: tarifa por día, días que se trabajan y cómo se registra el pago. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WorkSetupSheet(
    initial: WorkProfile?,
    options: WorkSetupOptions,
    onDismiss: () -> Unit,
    onSave: (rate: String, profile: WorkProfile) -> Boolean,
) {
    var rate by remember { mutableStateOf(initial?.settings?.dailyRateCents?.let(MoneyFormatter::toEditableText).orEmpty()) }
    var days by remember { mutableStateOf(initial?.settings?.usualDays ?: WorkSettings.DEFAULT_DAYS) }
    var categoryId by remember { mutableStateOf(initial?.categoryId) }
    var accountId by remember { mutableStateOf(initial?.accountId) }
    var payDay by remember { mutableStateOf(if (initial == null) DayOfWeek.SATURDAY else initial.payDay) }
    var autoPlan by remember { mutableStateOf(initial?.autoPlan ?: true) }
    var reminders by remember { mutableStateOf(initial?.reminders ?: true) }
    var error by remember { mutableStateOf(false) }
    val selectedCategory = categoryId?.takeIf { id -> options.incomeCategories.any { it.id == id } }
        ?: options.incomeCategories.firstOrNull { it.name == "Salario" }?.id
        ?: options.incomeCategories.firstOrNull()?.id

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
            Text("Mi trabajo", style = MaterialTheme.typography.titleLarge)
            MoneyField(
                value = rate,
                onValueChange = {
                    rate = it
                    error = false
                },
                label = "¿Cuánto te pagan por día?",
                isError = error,
                errorText = "Escribe cuánto te pagan y elige al menos un día",
            )
            Text("¿Qué días trabajas normalmente?", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DayOfWeek.entries.forEach { day ->
                    FilterChip(
                        selected = day in days,
                        onClick = {
                            days = if (day in days) days - day else days + day
                            error = false
                        },
                        label = { Text(DayInitials.getValue(day)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                "Los festivos de Colombia no se cuentan. Si a veces trabajas el sábado, déjalo sin marcar: " +
                    "cada semana te pregunto si fuiste.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("¿Qué día te pagan?", style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                DayOfWeek.entries.forEach { day ->
                    FilterChip(
                        selected = day == payDay,
                        onClick = { payDay = if (payDay == day) null else day },
                        label = { Text(DayInitials.getValue(day)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Text(
                payDay?.let { "Ese día te recuerdo registrar el pago de la semana." } ?: "Sin día fijo: registras el pago cuando llegue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SettingSwitch(
                title = "Armar el plan de la semana",
                subtitle = "Con cada pago creo un plan para que la plata te rinda hasta el siguiente.",
                checked = autoPlan,
                onCheckedChange = { autoPlan = it },
            )
            SettingSwitch(
                title = "Avisos del sábado y del pago",
                subtitle = "El sábado te pregunto si trabajaste y el día de pago si ya te pagaron.",
                checked = reminders,
                onCheckedChange = { reminders = it },
            )
            if (options.incomeCategories.isNotEmpty()) {
                Text("¿Con qué categoría guardo el pago?", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(options.incomeCategories, key = { it.id }) { category ->
                        FilterChip(
                            selected = category.id == selectedCategory,
                            onClick = { categoryId = category.id },
                            label = { Text(category.name) },
                            leadingIcon = { CategoryAvatar(category, size = 24.dp) },
                        )
                    }
                }
            }
            if (options.accounts.size > 1) {
                Text("¿A qué cuenta te llega?", style = MaterialTheme.typography.titleSmall)
                AccountChips(options.accounts, selectedId = accountId, onSelect = { accountId = it })
            }
            Button(
                onClick = {
                    val profile = WorkProfile(
                        settings = WorkSettings(usualDays = days),
                        categoryId = selectedCategory,
                        accountId = accountId,
                        payDay = payDay,
                        autoPlan = autoPlan,
                        reminders = reminders,
                    )
                    if (!onSave(rate, profile)) error = true
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).pressFeedback(),
                shape = MaterialTheme.shapes.large,
            ) { Text("Guardar") }
        }
    }
}

/** Confirma cuánto llegó de pago para registrarlo como ingreso. */
@Composable
internal fun PaymentDialog(weekStart: LocalDate, suggestedCents: Long, onDismiss: () -> Unit, onConfirm: (String) -> Boolean) {
    var amount by remember { mutableStateOf(MoneyFormatter.toEditableText(suggestedCents)) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Cuánto te pagaron?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Semana del ${weekStart.weekRangeLabel()}. Lo guardo como ingreso de hoy.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                MoneyField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        error = false
                    },
                    label = "Pago",
                    isError = error,
                    errorText = "Escribe un valor válido",
                )
            }
        },
        confirmButton = { TextButton(onClick = { if (!onConfirm(amount)) error = true }) { Text("Registrar") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Ajusta un día que no se paga igual: medio día, horas extra, un bono. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DayAdjustSheet(
    day: WorkDay,
    dailyRateCents: Long,
    onDismiss: () -> Unit,
    onSave: (amount: String, note: String) -> Boolean,
    onNotWorked: () -> Unit,
    onReset: () -> Unit,
) {
    val initialAmount = if (day.status.counts) day.amountCents else dailyRateCents
    var amount by remember { mutableStateOf(MoneyFormatter.toEditableText(initialAmount)) }
    var note by remember { mutableStateOf(day.mark?.note.orEmpty()) }
    var error by remember { mutableStateOf(false) }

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
            Text(
                "${day.date.dayOfWeek.fullName()} ${day.date.dayOfMonth}",
                style = MaterialTheme.typography.titleLarge,
            )
            day.holiday?.let { holiday ->
                Text("Festivo: ${holiday.name}", style = MaterialTheme.typography.bodySmall, color = FinanzasTheme.colors.warning)
            }
            Text("¿Cuánto te pagaron ese día?", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DayPreset.entries) { preset ->
                    val value = preset.amountFor(dailyRateCents)
                    FilterChip(
                        selected = MoneyFormatter.parseToCents(amount) == value,
                        onClick = {
                            amount = MoneyFormatter.toEditableText(value)
                            if (note.isBlank() || DayPreset.entries.any { it.label == note }) {
                                note = if (preset == DayPreset.FULL) "" else preset.label
                            }
                            error = false
                        },
                        label = { Text(preset.label) },
                    )
                }
            }
            MoneyField(
                value = amount,
                onValueChange = {
                    amount = it
                    error = false
                },
                label = "Valor del día",
                isError = error,
                errorText = "Escribe un valor válido",
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(30) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nota (opcional)") },
                placeholder = { Text("Ej: Horas extra, bono") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            Button(
                onClick = { if (!onSave(amount, note)) error = true },
                modifier = Modifier.fillMaxWidth().height(52.dp).pressFeedback(),
                shape = MaterialTheme.shapes.large,
            ) { Text("Guardar") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onNotWorked, modifier = Modifier.weight(1f).pressFeedback()) { Text("No trabajé") }
                if (day.mark != null) {
                    TextButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("Como estaba") }
                }
            }
        }
    }
}
