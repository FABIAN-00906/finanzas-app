package com.fabianmarin.finanzas.ui.recap

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.recap.RecapCalculator
import com.fabianmarin.finanzas.domain.recap.RecapPeriod
import com.fabianmarin.finanzas.domain.recap.RecapReport
import com.fabianmarin.finanzas.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class RecapViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    val period: RecapPeriod = savedStateHandle.get<String>(Routes.ARG_RECAP_PERIOD)
        ?.let { raw -> RecapPeriod.entries.firstOrNull { it.name == raw } }
        ?: RecapPeriod.MONTH

    private val _report = MutableStateFlow<RecapReport?>(null)
    val report: StateFlow<RecapReport?> = _report.asStateFlow()

    init {
        viewModelScope.launch {
            val today = LocalDate.now()
            val month = YearMonth.from(today)
            // El recap es una foto del momento: se carga una sola vez.
            val (current, previous) = when (period) {
                RecapPeriod.DAY ->
                    transactionRepository.observeRange(month.minusMonths(1), month).first().let { all ->
                        all.filter { it.date == today } to all.filter { it.date == today.minusDays(1) }
                    }
                RecapPeriod.MONTH ->
                    transactionRepository.observeMonth(month).first() to
                        transactionRepository.observeMonth(month.minusMonths(1)).first()
            }
            _report.value = RecapCalculator.compute(current, previous, period)
        }
    }
}
