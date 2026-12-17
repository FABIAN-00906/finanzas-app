package com.fabianmarin.finanzas.widget

import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.SpendingPlanRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.plan.PlanCalculator
import com.fabianmarin.finanzas.domain.widget.WidgetSummary
import com.fabianmarin.finanzas.domain.widget.WidgetSummaryComposer
import com.fabianmarin.finanzas.util.MoneyFormatter
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Reúne los datos del widget desde los repositorios. */
@Singleton
class WidgetSummaryLoader @Inject constructor(
    private val planRepository: SpendingPlanRepository,
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
) {
    suspend fun load(today: LocalDate = LocalDate.now()): WidgetSummary {
        val plan = planRepository.observeActive(today).first()
        val spentToday = transactionRepository.observeSum(TransactionType.EXPENSE, today, today).first()
        val progress = plan?.let {
            val spent = transactionRepository.observeSum(TransactionType.EXPENSE, it.startDate, today).first()
            PlanCalculator.progress(it, spent, spentToday, today)
        }
        val balance = accountRepository.observeTotalBalance().first()
        return WidgetSummaryComposer.compose(progress, balance, spentToday, MoneyFormatter::format)
    }

    /** Emite cada vez que cambia algo que el widget muestra. */
    fun changes(today: LocalDate = LocalDate.now()): Flow<Any> = combine(
        planRepository.observeActive(today),
        transactionRepository.observeSum(TransactionType.EXPENSE, today.withDayOfMonth(1), today),
        accountRepository.observeTotalBalance(),
    ) { plan, spent, balance -> Triple(plan, spent, balance) }
}
