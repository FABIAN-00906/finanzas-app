package com.fabianmarin.finanzas.ui.plan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.SpendingPlanRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.plan.PlanCalculator
import com.fabianmarin.finanzas.domain.plan.PlanProgress
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Duraciones sugeridas para un plan. */
enum class PlanDuration(val label: String, val days: Long?) {
    WEEK("1 semana", 7),
    FORTNIGHT("Quincena", 15),
    MONTH("1 mes", 30),
    TWO_MONTHS("2 meses", 60),
    END_OF_MONTH("Hasta fin de mes", null),
    ;

    fun endDate(start: LocalDate): LocalDate =
        days?.let { start.plusDays(it - 1) } ?: start.withDayOfMonth(start.lengthOfMonth())
}

data class PlanUiState(
    val progress: PlanProgress? = null,
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlanViewModel @Inject constructor(
    private val planRepository: SpendingPlanRepository,
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    val uiState: StateFlow<PlanUiState> = planRepository.observeActive(today)
        .flatMapLatest { plan ->
            if (plan == null) {
                flowOf(PlanUiState(progress = null, isLoading = false))
            } else {
                combine(
                    transactionRepository.observeSum(TransactionType.EXPENSE, plan.startDate, today),
                    transactionRepository.observeSum(TransactionType.EXPENSE, today, today),
                ) { spent, spentToday ->
                    PlanCalculator.progress(plan, spent, spentToday, today)
                }.map { PlanUiState(progress = it, isLoading = false) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanUiState())

    /** Guarda el plan. Devuelve false si el monto no es válido. */
    fun savePlan(id: Long?, name: String, amountText: String, startDate: LocalDate, duration: PlanDuration): Boolean {
        val cents = MoneyFormatter.parseToCents(amountText) ?: return false
        viewModelScope.launch {
            planRepository.save(
                id = id,
                name = name.ifBlank { "Mi plan" },
                amountCents = cents,
                startDate = startDate,
                endDate = duration.endDate(startDate),
            )
        }
        return true
    }

    fun deletePlan(id: Long) {
        viewModelScope.launch { planRepository.delete(id) }
    }
}
