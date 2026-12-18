package com.fabianmarin.finanzas.ui.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.ScheduledPaymentRepository
import com.fabianmarin.finanzas.data.repository.SpendingPlanRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.afford.AffordResult
import com.fabianmarin.finanzas.domain.afford.Affordability
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.PaymentScheduleCalculator
import com.fabianmarin.finanzas.domain.plan.PlanCalculator
import com.fabianmarin.finanzas.domain.plan.PlanProgress
import com.fabianmarin.finanzas.domain.streak.AntStreak
import com.fabianmarin.finanzas.domain.streak.AntStreakCalculator
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Lo que necesitan las herramientas del inicio para responder al momento. */
data class ToolsUiState(
    val availableCents: Long = 0,
    val upcomingPaymentsCents: Long = 0,
    val plan: PlanProgress? = null,
    val streak: AntStreak = AntStreak(currentDays = 0, bestDays = 0, brokenToday = false),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ToolsViewModel @Inject constructor(
    accountRepository: AccountRepository,
    paymentRepository: ScheduledPaymentRepository,
    planRepository: SpendingPlanRepository,
    private val transactionRepository: TransactionRepository,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    private val activePlan: Flow<PlanProgress?> = planRepository.observeActive(today).flatMapLatest { plan ->
        if (plan == null) {
            flowOf(null)
        } else {
            combine(
                transactionRepository.observeSum(TransactionType.EXPENSE, plan.startDate, today),
                transactionRepository.observeSum(TransactionType.EXPENSE, today, today),
            ) { spent, spentToday -> PlanCalculator.progress(plan, spent, spentToday, today) }
        }
    }

    private val streak: Flow<AntStreak> = transactionRepository
        .observeRange(YearMonth.from(today.minusDays(AntStreak.WINDOW_DAYS - 1)), YearMonth.from(today))
        .map { transactions -> AntStreakCalculator.compute(transactions, today) }

    val uiState: StateFlow<ToolsUiState> = combine(
        accountRepository.observeTotalBalance(),
        paymentRepository.observePending(),
        activePlan,
        streak,
    ) { balance, payments, plan, streak ->
        ToolsUiState(
            availableCents = balance,
            upcomingPaymentsCents = PaymentScheduleCalculator.compute(payments, balance, today).totalDueCents,
            plan = plan,
            streak = streak,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ToolsUiState())

    /** Responde "¿me alcanza?" para el valor escrito, o null si no es un valor válido. */
    fun checkAffordability(amountText: String): AffordResult? {
        val cents = MoneyFormatter.parseToCents(amountText)?.takeIf { it > 0 } ?: return null
        val state = uiState.value
        return Affordability.check(cents, state.availableCents, state.upcomingPaymentsCents, state.plan, MoneyFormatter::format)
    }
}
