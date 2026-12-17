package com.fabianmarin.finanzas.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.preferences.UserPreferencesRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.ThemeMode
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeUiState(
    val month: YearMonth = YearMonth.now(),
    val incomeCents: Long = 0,
    val expenseCents: Long = 0,
    val topExpenses: List<CategoryTotal> = emptyList(),
    val recent: List<Transaction> = emptyList(),
    val isLoading: Boolean = true,
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
) {
    val balanceCents: Long get() = incomeCents - expenseCents
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())

    val uiState: StateFlow<HomeUiState> = month.flatMapLatest { selected ->
        combine(
            transactionRepository.observeMonth(selected),
            transactionRepository.observeTotalsByCategory(TransactionType.EXPENSE, selected),
            transactionRepository.observeRecent(limit = 5),
            preferencesRepository.preferences,
        ) { monthTransactions, expenseTotals, recent, preferences ->
            HomeUiState(
                month = selected,
                incomeCents = monthTransactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                expenseCents = monthTransactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
                topExpenses = expenseTotals.take(4),
                recent = recent,
                isLoading = false,
                userName = preferences.userName.orEmpty(),
                themeMode = preferences.themeMode,
                notificationsEnabled = preferences.notificationsEnabled,
                appLockEnabled = preferences.appLockEnabled,
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun previousMonth() = month.update { it.minusMonths(1) }

    fun nextMonth() = month.update { it.plusMonths(1) }

    fun setMonth(value: YearMonth) = month.update { value }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { preferencesRepository.setUserName(name) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setNotificationsEnabled(enabled) }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAppLockEnabled(enabled) }
    }
}
