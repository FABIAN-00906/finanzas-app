package com.fabianmarin.finanzas.ui.budgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.BudgetRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.budget.BudgetCalculator
import com.fabianmarin.finanzas.domain.budget.BudgetProgress
import com.fabianmarin.finanzas.domain.budget.BudgetSummary
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BudgetsUiState(
    val month: YearMonth = YearMonth.now(),
    val items: List<BudgetProgress> = emptyList(),
    val summary: BudgetSummary = BudgetSummary(0, 0, 0, 0),
    /** Categorías de gasto que todavía no tienen presupuesto este mes. */
    val availableCategories: List<Category> = emptyList(),
    val isLoading: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val budgetRepository: BudgetRepository,
    private val transactionRepository: TransactionRepository,
    private val categoryRepository: CategoryRepository,
) : ViewModel() {

    private val month = MutableStateFlow(YearMonth.now())

    private val _message = MutableStateFlow<String?>(null)

    /** Mensaje puntual para mostrar en un Snackbar. */
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<BudgetsUiState> = month
        .flatMapLatest { selected ->
            combine(
                budgetRepository.observeMonth(selected),
                categoryRepository.observeByType(TransactionType.EXPENSE),
                transactionRepository.observeTotalsByCategory(TransactionType.EXPENSE, selected),
                transactionRepository.observeTotalsByCategory(TransactionType.INCOME, selected),
            ) { budgets, categories, expenseTotals, incomeTotals ->
                val progress = BudgetCalculator.progress(budgets, categories, expenseTotals)
                val budgetedIds = budgets.map { it.categoryId }.toSet()
                BudgetsUiState(
                    month = selected,
                    items = progress,
                    summary = BudgetCalculator.summary(
                        progress = progress,
                        incomeCents = incomeTotals.sumOf { it.totalCents },
                        totalExpenseCents = expenseTotals.sumOf { it.totalCents },
                    ),
                    availableCategories = categories.filterNot { it.id in budgetedIds },
                    isLoading = false,
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState())

    fun previousMonth() = month.update { it.minusMonths(1) }

    fun nextMonth() = month.update { it.plusMonths(1) }

    fun setMonth(value: YearMonth) = month.update { value }

    /** Guarda el presupuesto. Devuelve false si el monto no es válido. */
    fun saveBudget(categoryId: Long, amountText: String): Boolean {
        val cents = MoneyFormatter.parseToCents(amountText) ?: return false
        viewModelScope.launch {
            budgetRepository.setBudget(categoryId, month.value, cents)
            _message.value = "Presupuesto guardado"
        }
        return true
    }

    fun deleteBudget(budgetId: Long) {
        viewModelScope.launch {
            budgetRepository.delete(budgetId)
            _message.value = "Presupuesto eliminado"
        }
    }

    fun copyFromPreviousMonth() {
        viewModelScope.launch {
            val copied = budgetRepository.copyFromPreviousMonth(month.value)
            _message.value = if (copied == 0) {
                "El mes anterior no tiene presupuestos"
            } else {
                "Se copiaron los presupuestos del mes anterior"
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }
}
