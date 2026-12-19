package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.domain.model.SpendingPlan
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.plan.PlanCalculator
import com.fabianmarin.finanzas.domain.plan.PlanProgress
import com.fabianmarin.finanzas.domain.work.UpcomingExpenses
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * Estado del plan activo con la plata de los pagos agendados y gastos fijos ya apartada:
 * lo que cae dentro del plan no se puede gastar en el día a día, aunque todavía no haya llegado la fecha.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class PlanProgressRepository @Inject constructor(
    private val planRepository: SpendingPlanRepository,
    private val transactionRepository: TransactionRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val recurringRepository: RecurringTransactionRepository,
) {

    /** Plan activo en [today], o null si no hay ninguno. */
    fun observe(today: LocalDate): Flow<PlanProgress?> = planRepository.observeActive(today).flatMapLatest { plan ->
        if (plan == null) flowOf(null) else observe(plan, today)
    }

    suspend fun get(today: LocalDate): PlanProgress? = observe(today).first()

    private fun observe(plan: SpendingPlan, today: LocalDate): Flow<PlanProgress> = combine(
        transactionRepository.observeSum(TransactionType.EXPENSE, plan.startDate, today, planned = false),
        transactionRepository.observeSum(TransactionType.EXPENSE, today, today, planned = false),
        transactionRepository.observeSum(TransactionType.EXPENSE, plan.startDate, plan.endDate, planned = true),
        scheduledPaymentRepository.observePending(),
        recurringRepository.observeAll(),
    ) { spent, spentToday, plannedPaid, payments, recurring ->
        val reserved = UpcomingExpenses.between(payments, recurring, plan.startDate, plan.endDate).sumOf { it.amountCents }
        PlanCalculator.progress(
            plan = plan,
            spentCents = spent,
            spentTodayCents = spentToday,
            today = today,
            committedCents = plannedPaid + reserved,
            reservedCents = reserved,
        )
    }
}
