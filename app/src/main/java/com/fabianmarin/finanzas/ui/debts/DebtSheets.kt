package com.fabianmarin.finanzas.ui.debts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.debts.Debt
import com.fabianmarin.finanzas.domain.debts.DebtDirection
import com.fabianmarin.finanzas.domain.debts.DebtPayment
import com.fabianmarin.finanzas.domain.debts.DebtReminders
import com.fabianmarin.finanzas.domain.debts.DebtStatus
import com.fabianmarin.finanzas.ui.components.LocalDatePickerDialog
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.ui.components.rememberFullSheetState
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import com.fabianmarin.finanzas.util.whatsAppIntent
import java.time.LocalDate

@Composable
private fun MoneyField(value: String, onValueChange: (String) -> Unit, label: String, errorText: String?) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onValueChange(text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)) },
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        prefix = { Text("$ ") },
        isError = errorText != null,
        supportingText = { Text(errorText ?: MoneyFormatter.parseToCents(value)?.let(MoneyFormatter::format).orEmpty()) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = MaterialTheme.shapes.large,
    )
}

/** Crear o editar una deuda. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtSheet(
    initial: Debt?,
    defaultDirection: DebtDirection,
    onDismiss: () -> Unit,
    onSave: (person: String, direction: DebtDirection, amount: String, dueDate: LocalDate?, note: String) -> Boolean,
    onDelete: (Debt) -> Unit,
) {
    var direction by remember { mutableStateOf(initial?.direction ?: defaultDirection) }
    var person by remember { mutableStateOf(initial?.person.orEmpty()) }
    var amount by remember { mutableStateOf(initial?.amountCents?.let(MoneyFormatter::toEditableText).orEmpty()) }
    var dueDate by remember { mutableStateOf(initial?.dueDate) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var pickDate by remember { mutableStateOf(false) }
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
            Text(if (initial == null) "Nueva deuda" else "Editar deuda", style = MaterialTheme.typography.titleLarge)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                DebtDirection.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = direction == option,
                        onClick = { direction = option },
                        shape = SegmentedButtonDefaults.itemShape(index, DebtDirection.entries.size),
                    ) { Text(option.label) }
                }
            }
            OutlinedTextField(
                value = person,
                onValueChange = {
                    person = it.take(30)
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (direction == DebtDirection.OWED_TO_ME) "¿Quién te debe?" else "¿A quién le debes?") },
                placeholder = { Text("Ej: Andrés, la tienda") },
                singleLine = true,
                isError = error && person.isBlank(),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = MaterialTheme.shapes.large,
            )
            MoneyField(
                value = amount,
                onValueChange = {
                    amount = it
                    error = false
                },
                label = "¿Cuánto?",
                errorText = if (error) "Revisa la persona y el valor" else null,
            )
            OutlinedCard(onClick = { pickDate = true }, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                        Text(
                            "¿Para cuándo quedaron? (opcional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            dueDate?.friendlyName()?.replaceFirstChar { it.uppercase() } ?: "Sin fecha",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    if (dueDate != null) {
                        IconButton(onClick = { dueDate = null }) { Icon(Icons.Filled.Close, contentDescription = "Quitar fecha") }
                    }
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(40) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nota (opcional)") },
                placeholder = { Text("Ej: Préstamo para el arriendo") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                initial?.let { debt ->
                    OutlinedButton(onClick = { onDelete(debt) }, modifier = Modifier.weight(1f).height(52.dp).pressFeedback()) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = { if (!onSave(person, direction, amount, dueDate, note)) error = true },
                    modifier = Modifier.weight(1f).height(52.dp).pressFeedback(),
                ) { Text("Guardar") }
            }
        }
    }

    if (pickDate) {
        LocalDatePickerDialog(
            initialDate = dueDate ?: LocalDate.now().plusWeeks(1),
            onDismiss = { pickDate = false },
            onDateSelected = { dueDate = it },
        )
    }
}

/** Detalle de una deuda: cuánto falta, abonar, saldar y el historial de abonos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DebtDetailSheet(
    debt: Debt,
    status: DebtStatus,
    payments: List<DebtPayment>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onPay: (amount: String, onResult: (PaymentResult) -> Unit) -> Unit,
    onSettle: () -> Unit,
    onDeletePayment: (DebtPayment) -> Unit,
) {
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<PaymentResult?>(null) }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                PersonAvatar(debt, size = 52.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(debt.person, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${debt.direction.label} ${MoneyFormatter.format(
                            debt.remainingCents,
                        )} de ${MoneyFormatter.format(debt.amountCents)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Editar deuda") }
            }
            DebtStatusLine(debt, status, LocalDate.now())
            if (!debt.isSettled) {
                MoneyField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        error = null
                    },
                    label = if (debt.direction == DebtDirection.OWED_TO_ME) "¿Cuánto te abonaron?" else "¿Cuánto abonaste?",
                    errorText = when (error) {
                        PaymentResult.INVALID_AMOUNT -> "Ingresa un valor válido"
                        PaymentResult.TOO_MUCH -> "Solo faltan ${MoneyFormatter.format(debt.remainingCents)}"
                        else -> null
                    },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onSettle, modifier = Modifier.weight(1f).height(52.dp).pressFeedback()) { Text("Saldar todo") }
                    Button(
                        onClick = { onPay(amount) { result -> if (result == PaymentResult.SAVED) amount = "" else error = result } },
                        modifier = Modifier.weight(1f).height(52.dp).pressFeedback(),
                    ) { Text("Abonar") }
                }
                if (debt.direction == DebtDirection.OWED_TO_ME) {
                    val context = LocalContext.current
                    FilledTonalButton(
                        onClick = {
                            val message = DebtReminders.collectMessage(debt, LocalDate.now(), MoneyFormatter::format)
                            context.startActivity(whatsAppIntent(message))
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp).pressFeedback(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Cobrar por WhatsApp")
                    }
                }
            }
            if (payments.isNotEmpty()) {
                Text("Abonos", style = MaterialTheme.typography.titleSmall)
                payments.forEachIndexed { index, payment ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(payment.note.ifBlank { "Abono" }, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                payment.date.friendlyName().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            MoneyFormatter.format(payment.amountCents),
                            style = MaterialTheme.typography.titleSmall,
                            color = FinanzasTheme.colors.income,
                        )
                        IconButton(onClick = { onDeletePayment(payment) }) {
                            Icon(Icons.Filled.Close, contentDescription = "Borrar abono")
                        }
                    }
                }
            }
        }
    }
}
