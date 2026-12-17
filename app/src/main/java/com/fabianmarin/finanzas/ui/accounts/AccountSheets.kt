package com.fabianmarin.finanzas.ui.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.accounts.TransferError
import com.fabianmarin.finanzas.ui.components.AccountChips
import com.fabianmarin.finanzas.ui.components.CategoryIcons
import com.fabianmarin.finanzas.ui.components.LocalDatePickerDialog
import com.fabianmarin.finanzas.ui.theme.CategoryPalette
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName
import java.time.LocalDate

/** Íconos que tienen sentido para una cuenta. */
private val AccountIcons = listOf("wallet", "money", "bank", "card", "phone", "savings", "store", "home")

@Composable
fun AccountAvatar(account: Account, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(Color(account.color).copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(CategoryIcons.forKey(account.iconKey), contentDescription = null, tint = Color(account.color), modifier = Modifier.size(size * 0.5f))
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountSheet(
    initial: Account?,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, color: Long, initialBalance: String) -> Boolean,
    onArchive: (Account) -> Unit,
    onDelete: (Account) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var iconKey by remember { mutableStateOf(initial?.iconKey ?: AccountIcons.first()) }
    var color by remember { mutableStateOf(initial?.color ?: CategoryPalette.first()) }
    var initialBalance by remember {
        mutableStateOf(initial?.initialBalanceCents?.takeIf { it != 0L }?.let(MoneyFormatter::toEditableText).orEmpty())
    }
    var error by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(if (initial == null) "Nueva cuenta" else "Editar cuenta", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it.take(24)
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Nombre") },
                placeholder = { Text("Ej: Nequi, Efectivo, Bancolombia") },
                singleLine = true,
                isError = error,
                shape = MaterialTheme.shapes.large,
            )
            OutlinedTextField(
                value = initialBalance,
                onValueChange = { text ->
                    initialBalance = text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)
                    error = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("¿Cuánta plata tenía al empezar?") },
                prefix = { Text("$ ") },
                supportingText = { Text(if (error) "Revisa el nombre y el saldo" else "Saldo antes de registrar movimientos en Rendi") },
                isError = error,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.large,
            )
            Text("Ícono", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AccountIcons.forEach { key ->
                    val selected = key == iconKey
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (selected) Color(color).copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(2.dp, if (selected) Color(color) else Color.Transparent, CircleShape)
                            .clickable { iconKey = key },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            CategoryIcons.forKey(key),
                            contentDescription = key,
                            tint = if (selected) Color(color) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Text("Color", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CategoryPalette.forEach { option ->
                    Box(
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(option)).clickable { color = option },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (option == color) Icon(Icons.Filled.Check, contentDescription = "Color elegido", tint = Color.White)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            if (initial != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { onArchive(initial) }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text(if (initial.archived) "Activar" else "Archivar")
                    }
                    OutlinedButton(onClick = { onDelete(initial) }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("Eliminar", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Button(
                onClick = { if (!onSave(name, iconKey, color, initialBalance)) error = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Guardar") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferSheet(
    accounts: List<Account>,
    onDismiss: () -> Unit,
    onTransfer: (fromId: Long?, toId: Long?, amount: String, date: LocalDate, note: String) -> TransferError?,
) {
    var fromId by remember { mutableStateOf(accounts.getOrNull(0)?.id) }
    var toId by remember { mutableStateOf(accounts.getOrNull(1)?.id) }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var error by remember { mutableStateOf<TransferError?>(null) }
    var pickDate by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Transferir", style = MaterialTheme.typography.titleLarge)
            Text("Desde", style = MaterialTheme.typography.titleSmall)
            AccountChips(accounts, fromId, onSelect = {
                fromId = it
                error = null
            })
            Text("Hacia", style = MaterialTheme.typography.titleSmall)
            AccountChips(accounts, toId, onSelect = {
                toId = it
                error = null
            })
            OutlinedTextField(
                value = amount,
                onValueChange = { text ->
                    amount = text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Monto") },
                prefix = { Text("$ ") },
                isError = error != null,
                supportingText = { Text(error?.message ?: MoneyFormatter.parseToCents(amount)?.let(MoneyFormatter::format).orEmpty()) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.large,
            )
            OutlinedCard(onClick = { pickDate = true }, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(date.friendlyName().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyLarge)
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(60) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Nota (opcional)") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            Button(
                onClick = { error = onTransfer(fromId, toId, amount, date, note) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) { Text("Transferir") }
        }
    }

    if (pickDate) {
        LocalDatePickerDialog(initialDate = date, onDismiss = { pickDate = false }, onDateSelected = { date = it })
    }
}
