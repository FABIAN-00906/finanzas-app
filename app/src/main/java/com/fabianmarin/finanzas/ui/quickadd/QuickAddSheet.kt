package com.fabianmarin.finanzas.ui.quickadd

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.ui.components.AccountChips
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.components.RendiBrandGradient
import com.fabianmarin.finanzas.ui.components.bouncyClickable
import com.fabianmarin.finanzas.ui.components.glow
import com.fabianmarin.finanzas.ui.components.pressFeedback
import com.fabianmarin.finanzas.ui.components.rememberFullSheetState
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme

/** Botón flotante con un halo que "respira" para registrar un gasto en segundos. */
@Composable
fun QuickAddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val pulse = rememberInfiniteTransition(label = "pulse")
    val halo by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "halo",
    )
    Box(modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(60.dp)
                .graphicsLayer {
                    scaleX = halo
                    scaleY = halo
                    alpha = 0.35f
                }
                .clip(CircleShape)
                .background(Brush.linearGradient(RendiBrandGradient)),
        )
        Box(
            Modifier
                .size(60.dp)
                .bouncyClickable(onClick = onClick)
                .glow(FinanzasTheme.colors.glow, CircleShape)
                .clip(CircleShape)
                .background(Brush.linearGradient(RendiBrandGradient)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Bolt, contentDescription = "Gasto rápido", tint = Color.White, modifier = Modifier.size(30.dp))
        }
    }
}

/** Hoja para registrar un movimiento con fecha de hoy: monto, categoría y listo. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    state: QuickAddUiState,
    categories: List<Category>,
    accounts: List<Account>,
    onTypeChange: (TransactionType) -> Unit,
    onKey: (AmountKey) -> Unit,
    onCategorySelect: (Long) -> Unit,
    onAccountSelect: (Long) -> Unit,
    onNoteChange: (String) -> Unit,
    onVoice: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val accent by animateColorAsState(
        if (state.type == TransactionType.EXPENSE) FinanzasTheme.colors.expense else FinanzasTheme.colors.income,
        label = "accent",
    )
    val selectedId = state.categoryId ?: categories.firstOrNull()?.id
    val listen = rememberVoiceInput(onVoice)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberFullSheetState(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text("Registro rápido", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = listen, modifier = Modifier.pressFeedback()) {
                    Icon(Icons.Filled.Mic, contentDescription = "Registrar hablando", tint = MaterialTheme.colorScheme.primary)
                }
                FilterChip(
                    selected = state.type == TransactionType.EXPENSE,
                    onClick = { onTypeChange(TransactionType.EXPENSE) },
                    label = { Text("Gasto") },
                )
                Spacer(Modifier.width(6.dp))
                FilterChip(
                    selected = state.type == TransactionType.INCOME,
                    onClick = { onTypeChange(TransactionType.INCOME) },
                    label = { Text("Ingreso") },
                )
            }
            AmountDisplay(state.amountText, accent, state.error)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(categories, key = { it.id }) { category ->
                    val selected = category.id == selectedId
                    Column(
                        modifier = Modifier
                            .width(76.dp)
                            .bouncyClickable { onCategorySelect(category.id) }
                            .clip(MaterialTheme.shapes.large)
                            .border(
                                2.dp,
                                if (selected) Color(category.color) else Color.Transparent,
                                MaterialTheme.shapes.large,
                            )
                            .background(
                                if (selected) Color(category.color).copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                            .padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CategoryAvatar(category, size = 36.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            category.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
            AccountChips(
                accounts = accounts,
                selectedId = state.accountId,
                onSelect = onAccountSelect,
                contentPadding = PaddingValues(horizontal = 24.dp),
            )
            OutlinedTextField(
                value = state.note,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                placeholder = { Text("Nota (opcional)") },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
            )
            NumericKeypad(onKey = onKey, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(56.dp).pressFeedback(),
                shape = MaterialTheme.shapes.large,
            ) {
                Text("Guardar", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun AmountDisplay(amountText: String, accent: Color, error: String?) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "$ ${AmountInput.display(amountText)}",
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold, fontSize = 38.sp),
            color = if (amountText.isEmpty()) accent.copy(alpha = 0.4f) else accent,
            maxLines = 1,
            modifier = Modifier.semantics { contentDescription = "Monto" },
        )
        error?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}
