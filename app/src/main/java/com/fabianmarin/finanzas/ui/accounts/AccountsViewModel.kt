package com.fabianmarin.finanzas.ui.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.accounts.Transfer
import com.fabianmarin.finanzas.domain.accounts.TransferError
import com.fabianmarin.finanzas.domain.accounts.TransferValidator
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AccountsUiState(
    val accounts: List<Account> = emptyList(),
    val transfers: List<Transfer> = emptyList(),
    val totalCents: Long = 0,
    val isLoading: Boolean = true,
) {
    val activeAccounts: List<Account> get() = accounts.filter { !it.archived }
}

@HiltViewModel
class AccountsViewModel @Inject constructor(private val repository: AccountRepository) : ViewModel() {

    val uiState: StateFlow<AccountsUiState> = combine(
        repository.observeAccounts(),
        repository.observeRecentTransfers(),
        repository.observeTotalBalance(),
    ) { accounts, transfers, total ->
        AccountsUiState(accounts = accounts, transfers = transfers, totalCents = total, isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AccountsUiState())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** Guarda la cuenta. Devuelve false si falta el nombre o el saldo inicial no es válido. */
    fun save(id: Long?, name: String, iconKey: String, color: Long, initialBalanceText: String): Boolean {
        val initial = if (initialBalanceText.isBlank()) 0L else MoneyFormatter.parseToCents(initialBalanceText) ?: return false
        if (name.isBlank()) return false
        viewModelScope.launch { repository.save(id, name, iconKey, color, initial) }
        return true
    }

    fun setArchived(account: Account, archived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(account.id, archived)
            _message.value = if (archived) "${account.name} archivada" else "${account.name} activa de nuevo"
        }
    }

    fun delete(account: Account) {
        viewModelScope.launch {
            _message.value = if (repository.delete(account.id)) {
                "${account.name} eliminada"
            } else {
                "${account.name} tiene movimientos: archívala en lugar de borrarla"
            }
        }
    }

    /** Hace la transferencia y devuelve el error de validación, o null si salió bien. */
    fun transfer(fromId: Long?, toId: Long?, amountText: String, date: LocalDate, note: String): TransferError? {
        val amount = MoneyFormatter.parseToCents(amountText)
        val error = TransferValidator.validate(fromId, toId, amount)
        if (error != null || fromId == null || toId == null || amount == null) return error ?: TransferError.INVALID_AMOUNT
        viewModelScope.launch {
            repository.transfer(fromId, toId, amount, date, note)
            _message.value = "✅ Transferencia de ${MoneyFormatter.format(amount)} registrada"
        }
        return null
    }

    fun deleteTransfer(transfer: Transfer) {
        viewModelScope.launch { repository.deleteTransfer(transfer.id) }
    }

    fun messageShown() {
        _message.value = null
    }
}
