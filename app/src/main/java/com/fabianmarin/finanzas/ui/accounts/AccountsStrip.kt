package com.fabianmarin.finanzas.ui.accounts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.SectionHeader
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter

/** Saldos de las cuentas en el inicio, deslizables. */
@Composable
fun AccountsStrip(
    onOpenAccounts: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accounts = state.activeAccounts
    if (accounts.isEmpty()) return

    Column(modifier) {
        SectionHeader(
            title = "Mis cuentas",
            actionLabel = "Administrar",
            onAction = onOpenAccounts,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp),
        )
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(accounts, key = { it.id }) { account ->
                Card(
                    onClick = onOpenAccounts,
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Column(Modifier.padding(14.dp).width(128.dp)) {
                        AccountAvatar(account, size = 32.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(account.name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        Text(
                            MoneyFormatter.formatSignedIfNegative(account.balanceCents),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (account.balanceCents < 0) FinanzasTheme.colors.expense else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
