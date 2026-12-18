package com.fabianmarin.finanzas.ui.goals

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.goals.GoalContribution
import com.fabianmarin.finanzas.domain.goals.SavingsGoal
import com.fabianmarin.finanzas.ui.components.ColorPicker
import com.fabianmarin.finanzas.ui.components.IconPicker
import com.fabianmarin.finanzas.ui.components.LocalDatePickerDialog
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.ui.components.rememberFullSheetState
import com.fabianmarin.finanzas.ui.theme.CategoryPalette
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import java.time.LocalDate

/** Íconos que tienen sentido para una meta. */
private val GoalIcons = listOf("savings", "travel", "phone", "home", "car", "school", "gift", "health", "gaming", "baby", "pets", "money")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalSheet(
    initial: SavingsGoal?,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, color: Long, target: String, deadline: LocalDate?) -> Boolean,
    onDelete: (SavingsGoal) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var target by remember { mutableStateOf(initial?.targetCents?.let(MoneyFormatter::toEditableText).orEmpty()) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: GoalIcons.first()) }
    var color by remember { mutableStateOf(initial?.color ?: CategoryPalette[3]) }
    var deadline by remember { mutableStateOf(initial?.deadline) }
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
            Text(if (initial == null) "Nueva meta" else "Editar meta", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(30)
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("¿Para qué ahorras?") },
                placeholder = { Text("Ej: Viaje a Cartagena") },
                singleLine = true,
                isError = error,
                shape = MaterialTheme.shapes.large,
            )
            OutlinedTextField(
                value = target,
                onValueChange = { text ->
                    target = text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("¿Cuánto necesitas?") },
                prefix = { Text("$ ") },
                isError = error,
                supportingText = {
                    Text(
                        if (error) {
                            "Revisa el nombre y el valor"
                        } else {
                            MoneyFormatter.parseToCents(
                                target,
                            )?.let(MoneyFormatter::format).orEmpty()
                        },
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.large,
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
                            "Fecha límite (opcional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            deadline?.friendlyName()?.replaceFirstChar { it.uppercase() } ?: "Sin fecha",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                    if (deadline != null) {
                        IconButton(onClick = { deadline = null }) { Icon(Icons.Filled.Close, contentDescription = "Quitar fecha") }
                    }
                }
            }
            Text("Ícono", style = MaterialTheme.typography.titleSmall)
            IconPicker(keys = GoalIcons, selected = iconKey, color = color, onSelect = { iconKey = it })
            Text("Color", style = MaterialTheme.typography.titleSmall)
            ColorPicker(selected = color, onSelect = { color = it })
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                initial?.let { goal ->
                    OutlinedButton(onClick = { onDelete(goal) }, modifier = Modifier.weight(1f).height(52.dp).pressFeedback()) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = { if (!onSave(name, iconKey, color, target, deadline)) error = true },
                    modifier = Modifier.weight(1f).height(52.dp).pressFeedback(),
                ) { Text("Guardar") }
            }
        }
    }

    if (pickDate) {
        LocalDatePickerDialog(
            initialDate = deadline ?: LocalDate.now().plusMonths(6),
            onDismiss = { pickDate = false },
            onDateSelected = { deadline = it },
        )
    }
}

/** Detalle de una meta: progreso, abonar o retirar y el historial. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailSheet(
    item: GoalItem,
    contributions: List<GoalContribution>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onMove: (amount: String, withdraw: Boolean, onResult: (MoveResult) -> Unit) -> Unit,
    onDeleteContribution: (GoalContribution) -> Unit,
) {
    val goal = item.goal
    var withdraw by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<MoveResult?>(null) }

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
                GoalAvatar(goal, size = 52.dp)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(goal.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${MoneyFormatter.format(goal.savedCents.coerceAtLeast(0))} de ${MoneyFormatter.format(goal.targetCents)}" +
                            (goal.deadline?.let { " · hasta ${it.friendlyName()}" } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Editar meta") }
            }
            StatusLine(item)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(false to "Abonar", true to "Retirar").forEachIndexed { index, (option, label) ->
                    SegmentedButton(
                        selected = withdraw == option,
                        onClick = {
                            withdraw = option
                            error = null
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                    ) { Text(label) }
                }
            }
            OutlinedTextField(
                value = amount,
                onValueChange = { text ->
                    amount = text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(if (withdraw) "¿Cuánto vas a sacar?" else "¿Cuánto vas a apartar?") },
                prefix = { Text("$ ") },
                isError = error != null,
                supportingText = {
                    Text(
                        when (error) {
                            MoveResult.INVALID_AMOUNT -> "Ingresa un valor válido"
                            MoveResult.NOT_ENOUGH -> "No puedes sacar más de lo ahorrado"
                            else -> MoneyFormatter.parseToCents(amount)?.let(MoneyFormatter::format).orEmpty()
                        },
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.large,
            )
            Button(
                onClick = {
                    onMove(amount, withdraw) { result ->
                        if (result == MoveResult.SAVED) amount = "" else error = result
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp).pressFeedback(),
            ) { Text(if (withdraw) "Retirar" else "Abonar") }

            if (contributions.isNotEmpty()) {
                Text("Historial", style = MaterialTheme.typography.titleSmall)
                contributions.forEachIndexed { index, contribution ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ContributionRow(contribution, onDelete = { onDeleteContribution(contribution) })
                }
            }
        }
    }
}

@Composable
private fun ContributionRow(contribution: GoalContribution, onDelete: () -> Unit) {
    val isDeposit = contribution.amountCents > 0
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(if (isDeposit) "Abono" else "Retiro", style = MaterialTheme.typography.bodyLarge)
            Text(
                contribution.date.friendlyName().replaceFirstChar { it.uppercase() } +
                    contribution.note.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            MoneyFormatter.formatSigned(contribution.amountCents, positive = isDeposit),
            style = MaterialTheme.typography.titleSmall,
            color = if (isDeposit) FinanzasTheme.colors.income else FinanzasTheme.colors.expense,
        )
        IconButton(onClick = onDelete) { Icon(Icons.Filled.Close, contentDescription = "Borrar movimiento de la meta") }
    }
}
