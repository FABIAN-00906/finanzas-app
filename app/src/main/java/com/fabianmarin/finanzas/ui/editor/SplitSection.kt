package com.fabianmarin.finanzas.ui.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.fabianmarin.finanzas.domain.debts.SplitExpense
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter

/** "Lo dividí con alguien": lo que ponen los demás queda en Deudas como plata que me deben. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SplitSection(
    split: SplitDraft?,
    othersShareCents: Long?,
    onEnabledChange: (Boolean) -> Unit,
    onPersonChange: (String) -> Unit,
    onPeopleChange: (Int) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("🤝 Lo dividí con alguien", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Pagaste todo y te devuelven su parte",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = split != null, onCheckedChange = onEnabledChange)
        }
        AnimatedVisibility(
            visible = split != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            val draft = split ?: SplitDraft()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.person,
                    onValueChange = onPersonChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("¿Con quién?") },
                    isError = draft.error != null,
                    supportingText = { Text(draft.error ?: "Te devuelve su parte cuando te pague") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = MaterialTheme.shapes.medium,
                )
                Text("¿Entre cuántos? (contándote)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (SplitExpense.MIN_PEOPLE..SplitExpense.MAX_PEOPLE).forEach { people ->
                        FilterChip(
                            selected = draft.people == people,
                            onClick = { onPeopleChange(people) },
                            label = { Text(people.toString()) },
                        )
                    }
                }
                othersShareCents?.let { owed ->
                    Text(
                        "Te deben ${MoneyFormatter.format(owed)}: quedará en Deudas",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = FinanzasTheme.colors.income,
                    )
                }
            }
        }
    }
}
