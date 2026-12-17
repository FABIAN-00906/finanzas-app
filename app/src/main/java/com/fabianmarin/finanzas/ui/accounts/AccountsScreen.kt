package com.fabianmarin.finanzas.ui.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.accounts.Transfer
import com.fabianmarin.finanzas.ui.AppViewModelProvider
import com.fabianmarin.finanzas.ui.components.AnimatedMoneyText
import com.fabianmarin.finanzas.ui.components.SectionHeader
import com.fabianmarin.finanzas.ui.components.enterAnimation
import com.fabianmarin.finanzas.ui.theme.FinanzasTheme
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.friendlyName

/** Cuentas y bolsillos: saldo de cada una, transferencias entre ellas y administración. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    onBack: () -> Unit,
    viewModel: AccountsViewModel = viewModel(factory = AppViewModelProvider.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editing by remember { mutableStateOf<Account?>(null) }
    var creating by remember { mutableStateOf(false) }
    var transferring by remember { mutableStateOf(false) }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.messageShown()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Cuentas y bolsillos") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    IconButton(onClick = { creating = true }) { Icon(Icons.Filled.Add, contentDescription = "Nueva cuenta") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item {
                TotalCard(
                    totalCents = state.totalCents,
                    accountCount = state.activeAccounts.size,
                    canTransfer = state.activeAccounts.size > 1,
                    onTransfer = { transferring = true },
                    modifier = Modifier.padding(16.dp).enterAnimation(0),
                )
            }
            items(state.accounts, key = { it.id }) { account ->
                AccountRow(account = account, onClick = { editing = account }, modifier = Modifier.animateItem())
            }
            if (state.transfers.isNotEmpty()) {
                item {
                    SectionHeader("Transferencias recientes", modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp))
                }
                items(state.transfers, key = { "t${it.id}" }) { transfer ->
                    TransferRow(transfer, onDelete = { viewModel.deleteTransfer(transfer) }, modifier = Modifier.animateItem())
                }
            }
        }
    }

    if (creating || editing != null) {
        AccountSheet(
            initial = editing,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { name, icon, color, initial ->
                viewModel.save(editing?.id, name, icon, color, initial).also { saved ->
                    if (saved) {
                        creating = false
                        editing = null
                    }
                }
            },
            onArchive = { account ->
                viewModel.setArchived(account, !account.archived)
                editing = null
            },
            onDelete = { account ->
                viewModel.delete(account)
                editing = null
            },
        )
    }

    if (transferring) {
        TransferSheet(
            accounts = state.activeAccounts,
            onDismiss = { transferring = false },
            onTransfer = { from, to, amount, date, note ->
                viewModel.transfer(from, to, amount, date, note).also { error -> if (error == null) transferring = false }
            },
        )
    }
}

@Composable
private fun TotalCard(
    totalCents: Long,
    accountCount: Int,
    canTransfer: Boolean,
    onTransfer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(FinanzasTheme.colors.heroGradient))
            .padding(20.dp),
    ) {
        Text("Plata total", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f))
        AnimatedMoneyText(
            cents = totalCents,
            format = MoneyFormatter::formatSignedIfNegative,
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
        )
        Text(
            if (accountCount == 1) "En 1 cuenta" else "Repartida en $accountCount cuentas",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.75f),
        )
        if (canTransfer) {
            Spacer(Modifier.height(14.dp))
            FilledTonalButton(onClick = onTransfer) {
                Icon(Icons.Filled.SwapHoriz, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Transferir entre cuentas")
            }
        }
    }
}

@Composable
private fun AccountRow(account: Account, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(if (account.archived) 0.5f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AccountAvatar(account)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(account.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (account.archived) {
                Text("Archivada", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(
            MoneyFormatter.formatSignedIfNegative(account.balanceCents),
            style = MaterialTheme.typography.titleSmall,
            color = if (account.balanceCents < 0) FinanzasTheme.colors.expense else MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun TransferRow(transfer: Transfer, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f)) {
            Text("${transfer.fromName} → ${transfer.toName}", style = MaterialTheme.typography.bodyMedium)
            Text(
                transfer.date.friendlyName().replaceFirstChar { it.uppercase() } +
                    if (transfer.note.isBlank()) "" else " · ${transfer.note}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(MoneyFormatter.format(transfer.amountCents), style = MaterialTheme.typography.labelLarge)
        IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.Delete, contentDescription = "Borrar transferencia", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
