package com.fabianmarin.finanzas.ui.statistics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.statistics.SpendingCalendar
import com.fabianmarin.finanzas.domain.statistics.SpendingCalendarCalculator
import com.fabianmarin.finanzas.domain.statistics.Statistics
import com.fabianmarin.finanzas.domain.statistics.StatisticsCalculator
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

data class StatisticsUiState(
    val month: YearMonth = YearMonth.now(),
    val sliceType: TransactionType = TransactionType.EXPENSE,
    val statistics: Statistics? = null,
    val calendar: SpendingCalendar? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatisticsViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())
    private val sliceType = MutableStateFlow(TransactionType.EXPENSE)

    val uiState: StateFlow<StatisticsUiState> = month
        .flatMapLatest { selected ->
            combine(
                transactionRepository.observeRange(selected.minusMonths(HISTORY_MONTHS - 1L), selected),
                sliceType,
            ) { transactions, type ->
                StatisticsUiState(
                    month = selected,
                    sliceType = type,
                    statistics = StatisticsCalculator.compute(transactions, selected, type, HISTORY_MONTHS),
                    calendar = SpendingCalendarCalculator.compute(transactions, selected),
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StatisticsUiState())

    fun previousMonth() = month.update { it.minusMonths(1) }

    fun nextMonth() = month.update { it.plusMonths(1) }

    fun setMonth(value: YearMonth) = month.update { value }

    fun setSliceType(type: TransactionType) = sliceType.update { type }

    private companion object {
        const val HISTORY_MONTHS = 6
    }
}
