package com.fabianmarin.finanzas.ui.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.SectionHeader

/** Sección del inicio con los presupuestos más comprometidos del mes actual. */
@Composable
fun BudgetHomeSummary(
    onOpenBudgets: () -> Unit,
    viewModel: BudgetsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.items.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(
            title = "Presupuestos del mes",
            actionLabel = "Ver todos",
            onAction = onOpenBudgets,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp),
        )
        state.items.take(3).forEach { item ->
            BudgetItemCard(item = item, onClick = onOpenBudgets, modifier = Modifier.padding(horizontal = 16.dp))
        }
    }
}
