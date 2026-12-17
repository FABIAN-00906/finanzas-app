package com.fabianmarin.finanzas.ui.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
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

enum class TransactionFilter(val label: String) {
    ALL("Todos"),
    INCOME("Ingresos"),
    EXPENSE("Gastos"),
}

/** Movimientos de un mismo día con su total neto. */
data class DayGroup(
    val date: LocalDate,
    val transactions: List<Transaction>,
) {
    val netCents: Long
        get() = transactions.sumOf { if (it.type == TransactionType.INCOME) it.amountCents else -it.amountCents }
}

data class TransactionsUiState(
    val month: YearMonth = YearMonth.now(),
    val filter: TransactionFilter = TransactionFilter.ALL,
    val query: String = "",
    val groups: List<DayGroup> = emptyList(),
    val incomeCents: Long = 0,
    val expenseCents: Long = 0,
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val filter = MutableStateFlow(TransactionFilter.ALL)
    private val query = MutableStateFlow("")

    val uiState: StateFlow<TransactionsUiState> = month
        .flatMapLatest { selected ->
            combine(transactionRepository.observeMonth(selected), filter, query) { transactions, currentFilter, text ->
                val visible = transactions
                    .filter { transaction ->
                        when (currentFilter) {
                            TransactionFilter.ALL -> true
                            TransactionFilter.INCOME -> transaction.type == TransactionType.INCOME
                            TransactionFilter.EXPENSE -> transaction.type == TransactionType.EXPENSE
                        }
                    }
                    .filter { transaction ->
                        text.isBlank() ||
                            transaction.note.contains(text, ignoreCase = true) ||
                            transaction.category.name.contains(text, ignoreCase = true)
                    }
                TransactionsUiState(
                    month = selected,
                    filter = currentFilter,
                    query = text,
                    groups = groupByDay(visible),
                    incomeCents = visible.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                    expenseCents = visible.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
                    isLoading = false,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TransactionsUiState())

    fun previousMonth() = month.update { it.minusMonths(1) }

    fun nextMonth() = month.update { it.plusMonths(1) }

    fun setMonth(value: YearMonth) = month.update { value }

    fun setFilter(value: TransactionFilter) = filter.update { value }

    fun setQuery(value: String) = query.update { value }

    companion object {
        fun groupByDay(transactions: List<Transaction>): List<DayGroup> = transactions
            .groupBy { it.date }
            .toSortedMap(compareByDescending { it })
            .map { (date, items) -> DayGroup(date, items) }
    }
}
