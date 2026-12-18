package com.fabianmarin.finanzas.ui.payments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import com.fabianmarin.finanzas.ui.components.CategoryIcons
import com.fabianmarin.finanzas.ui.components.LocalDatePickerDialog
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.ui.components.rememberFullSheetState
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import java.time.LocalDate

/** Datos iniciales del formulario: pago nuevo (id = null) o edición. */
data class PaymentForm(
    val id: Long? = null,
    val name: String = "",
    val amountText: String = "",
    val categoryId: Long? = null,
    val dueDate: LocalDate = LocalDate.now(),
    val recurrence: Recurrence = Recurrence.MONTHLY,
) {
    companion object {
        fun from(payment: ScheduledPayment) = PaymentForm(
            id = payment.id,
            name = payment.name,
            amountText = MoneyFormatter.toEditableText(payment.amountCents),
            categoryId = payment.category.id,
            dueDate = payment.dueDate,
            recurrence = payment.recurrence,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaymentSheet(
    initial: PaymentForm,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (id: Long?, name: String, amount: String, categoryId: Long, date: LocalDate, recurrence: Recurrence) -> Boolean,
    onDelete: (Long) -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var amount by remember { mutableStateOf(initial.amountText) }
    var categoryId by remember { mutableStateOf(initial.categoryId) }
    var dueDate by remember { mutableStateOf(initial.dueDate) }
    var recurrence by remember { mutableStateOf(initial.recurrence) }
    var error by remember { mutableStateOf<String?>(null) }
    var pickDate by remember { mutableStateOf(false) }
    val selectedCategory = categoryId ?: categories.firstOrNull()?.id

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberFullSheetState(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(if (initial.id == null) "Agendar pago" else "Editar pago", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("¿Qué vas a pagar?") },
                placeholder = { Text("Ej: Arriendo") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            OutlinedTextField(
                value = amount,
                onValueChange = { text ->
                    amount = text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Valor") },
                prefix = { Text("$ ") },
                singleLine = true,
                isError = error != null,
                supportingText = { Text(error ?: MoneyFormatter.parseToCents(amount)?.let(MoneyFormatter::format).orEmpty()) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.large,
            )
            OutlinedCard(onClick = { pickDate = true }, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Fecha de pago",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(dueDate.friendlyName().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            Text("¿Se repite?", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Recurrence.entries.forEach { option ->
                    FilterChip(selected = recurrence == option, onClick = { recurrence = option }, label = { Text(option.label) })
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
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                initial.id?.let { id ->
                    OutlinedButton(onClick = { onDelete(id) }, modifier = Modifier.weight(1f).height(52.dp).pressFeedback()) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        val category = selectedCategory
                        if (category == null || !onSave(initial.id, name, amount, category, dueDate, recurrence)) {
                            error = "Ingresa un valor válido"
                        }
                    },
                    modifier = Modifier.weight(1f).height(52.dp).pressFeedback(),
                ) { Text("Guardar") }
            }
        }
    }

    if (pickDate) {
        LocalDatePickerDialog(initialDate = dueDate, onDismiss = { pickDate = false }, onDateSelected = { dueDate = it })
    }
}
