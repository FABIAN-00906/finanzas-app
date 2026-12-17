package com.fabianmarin.finanzas.ui.payments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fabianmarin.finanzas.ui.components.CategoryAvatar
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName

/** Resumen de los próximos pagos para el inicio. No se muestra si no hay pagos agendados. */
@Composable
fun UpcomingPaymentsCard(onOpenPayments: () -> Unit, modifier: Modifier = Modifier, viewModel: PaymentsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val summary = state.summary ?: return
    val upcoming = summary.occurrences.take(MAX_ITEMS)
    if (upcoming.isEmpty()) return

    Card(
        onClick = onOpenPayments,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(
                    "Próximos pagos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (summary.shortfallCents > 0) "Te faltan ${MoneyFormatter.formatCompact(summary.shortfallCents)}" else "Te alcanza ✓",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (summary.shortfallCents > 0) FinanzasTheme.colors.expense else FinanzasTheme.colors.income,
                )
            }
            upcoming.forEach { occurrence ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryAvatar(occurrence.payment.category, size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(occurrence.payment.name, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            occurrence.date.friendlyName().replaceFirstChar { it.uppercase() },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(MoneyFormatter.format(occurrence.payment.amountCents), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

private const val MAX_ITEMS = 3
