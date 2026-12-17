package com.fabianmarin.finanzas.ui.goals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.SavingsGoalRepository
import com.fabianmarin.finanzas.domain.goals.GoalCalculator
import com.fabianmarin.finanzas.domain.goals.GoalContribution
import com.fabianmarin.finanzas.domain.goals.GoalProgress
import com.fabianmarin.finanzas.domain.goals.SavingsGoal
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GoalItem(val goal: SavingsGoal, val progress: GoalProgress)

data class GoalsUiState(
    val goals: List<GoalItem> = emptyList(),
    val totalSavedCents: Long = 0,
    val totalTargetCents: Long = 0,
)

enum class MoveResult { SAVED, INVALID_AMOUNT, NOT_ENOUGH }

@HiltViewModel
class GoalsViewModel @Inject constructor(
    private val repository: SavingsGoalRepository,
    private val clock: Clock,
) : ViewModel() {

    val uiState: StateFlow<GoalsUiState> = combine(repository.observeGoals(), repository.observeTotalSaved()) { goals, total ->
        val date = LocalDate.now(clock)
        GoalsUiState(
            goals = goals.map { GoalItem(it, GoalCalculator.progress(it, date)) },
            totalSavedCents = total,
            totalTargetCents = goals.sumOf { it.targetCents },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GoalsUiState())

    private val selectedGoalId = MutableStateFlow<Long?>(null)

    /** Historial de abonos de la meta abierta en el detalle. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val contributions: StateFlow<List<GoalContribution>> = selectedGoalId
        .flatMapLatest { id -> id?.let(repository::observeContributions) ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun select(goalId: Long?) {
        selectedGoalId.value = goalId
    }

    /** Guarda la meta. Devuelve false si falta el nombre o el valor. */
    @Suppress("LongParameterList")
    fun save(id: Long?, name: String, iconKey: String, color: Long, targetText: String, deadline: LocalDate?): Boolean {
        val target = MoneyFormatter.parseToCents(targetText)?.takeIf { it > 0 } ?: return false
        if (name.isBlank()) return false
        viewModelScope.launch { repository.save(id, name, iconKey, color, target, deadline) }
        return true
    }

    fun delete(goal: SavingsGoal) {
        if (selectedGoalId.value == goal.id) selectedGoalId.value = null
        viewModelScope.launch { repository.delete(goal.id) }
    }

    /** Abona o retira plata de la meta. Se valida antes de guardar para avisar en el formulario. */
    fun move(goal: SavingsGoal, amountText: String, withdraw: Boolean, onResult: (MoveResult) -> Unit) {
        val amount = MoneyFormatter.parseToCents(amountText)?.takeIf { it > 0 }
        if (amount == null) {
            onResult(MoveResult.INVALID_AMOUNT)
            return
        }
        viewModelScope.launch {
            val ok = if (withdraw) {
                repository.withdraw(goal.id, amount, LocalDate.now(clock))
            } else {
                repository.deposit(goal.id, amount, LocalDate.now(clock))
                true
            }
            onResult(if (ok) MoveResult.SAVED else MoveResult.NOT_ENOUGH)
        }
    }

    /** Borra un abono o retiro; [onBlocked] avisa si esa plata ya se retiró. */
    fun deleteContribution(contribution: GoalContribution, onBlocked: () -> Unit) {
        viewModelScope.launch { if (!repository.deleteContribution(contribution.id)) onBlocked() }
    }
}
