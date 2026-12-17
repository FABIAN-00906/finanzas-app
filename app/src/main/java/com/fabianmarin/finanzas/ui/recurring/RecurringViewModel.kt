package com.fabianmarin.finanzas.ui.recurring

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.RecurringTransactionRepository
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.recurring.RecurringTransaction
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RecurringViewModel @Inject constructor(
    private val repository: RecurringTransactionRepository,
    categoryRepository: CategoryRepository,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    val items: StateFlow<List<RecurringTransaction>> = repository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val expenseCategories: StateFlow<List<Category>> = categoryRepository.observeByType(TransactionType.EXPENSE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val incomeCategories: StateFlow<List<Category>> = categoryRepository.observeByType(TransactionType.INCOME)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val accounts: StateFlow<List<Account>> = accountRepository.observeAccounts()
        .map { list -> list.filter { !it.archived } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Guarda el movimiento fijo. Devuelve false si faltan datos. */
    @Suppress("LongParameterList")
    fun save(
        id: Long?,
        name: String,
        amountText: String,
        type: TransactionType,
        categoryId: Long?,
        accountId: Long?,
        recurrence: Recurrence,
        startDate: LocalDate,
    ): Boolean {
        val amount = MoneyFormatter.parseToCents(amountText)?.takeIf { it > 0 } ?: return false
        if (categoryId == null || recurrence == Recurrence.NONE) return false
        viewModelScope.launch {
            repository.save(
                id = id,
                name = name.ifBlank { if (type == TransactionType.INCOME) "Ingreso fijo" else "Gasto fijo" },
                amountCents = amount,
                type = type,
                categoryId = categoryId,
                accountId = accountId ?: accountRepository.defaultAccountId(),
                recurrence = recurrence,
                startDate = startDate,
            )
            // Si la fecha de inicio es hoy o ya pasó, se registra de una vez.
            repository.applyDue(LocalDate.now())
        }
        return true
    }

    fun setActive(item: RecurringTransaction, active: Boolean) {
        viewModelScope.launch { repository.setActive(item.id, active) }
    }

    fun delete(item: RecurringTransaction) {
        viewModelScope.launch { repository.delete(item.id) }
    }
}
