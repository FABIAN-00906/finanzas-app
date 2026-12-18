package com.fabianmarin.finanzas.ui.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.WorkRepository
import com.fabianmarin.finanzas.domain.work.WorkCalendar
import com.fabianmarin.finanzas.domain.work.WorkYear
import com.fabianmarin.finanzas.domain.work.WorkYearSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class WorkYearUiState(
    val isLoading: Boolean = true,
    val year: Int,
    val today: LocalDate,
    val summary: WorkYearSummary? = null,
    /** Mes tocado en la gráfica; por defecto el actual si es este año. */
    val selectedMonth: YearMonth? = null,
) {
    val isCurrentYear: Boolean get() = year == today.year
    val canGoForward: Boolean get() = year < today.year + 1
}

/** Resumen del año de "Mi trabajo": lo ganado mes a mes, lo que falta y lo que ya llegó. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkYearViewModel @Inject constructor(private val repository: WorkRepository, private val clock: Clock) : ViewModel() {

    private val year = MutableStateFlow(LocalDate.now(clock).year)
    private val selectedMonth = MutableStateFlow<YearMonth?>(null)

    val uiState: StateFlow<WorkYearUiState> = year
        .flatMapLatest(::observeYear)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            LocalDate.now(clock).let { WorkYearUiState(year = it.year, today = it) },
        )

    private fun observeYear(value: Int): Flow<WorkYearUiState> {
        val today = LocalDate.now(clock)
        val first = LocalDate.of(value, 1, 1)
        val last = LocalDate.of(value, 12, 31)
        // Los pagos se agrupan por el día en que llegaron: la semana pagada puede empezar en diciembre del año anterior.
        val paymentsFrom = WorkCalendar.weekStartOf(first).minusWeeks(1)
        return combine(
            repository.observeProfile(),
            repository.observeMarks(first, last),
            repository.observePayments(paymentsFrom, last),
            selectedMonth,
        ) { profile, marks, payments, selected ->
            val summary = profile?.let {
                WorkYear.summary(value, it.settings, marks, payments.filter { payment -> payment.paidOn.year == value }, today)
            }
            WorkYearUiState(
                isLoading = false,
                year = value,
                today = today,
                summary = summary,
                selectedMonth = selected?.takeIf { it.year == value } ?: YearMonth.from(today).takeIf { it.year == value },
            )
        }
    }

    fun previousYear() = setYear(year.value - 1)

    fun nextYear() = setYear(year.value + 1)

    fun selectMonth(month: YearMonth) {
        selectedMonth.value = month
    }

    private fun setYear(value: Int) {
        if (value > LocalDate.now(clock).year + 1) return
        selectedMonth.value = null
        year.value = value
    }
}
