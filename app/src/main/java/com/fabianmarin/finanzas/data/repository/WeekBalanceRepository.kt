package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.summary.WeekBalance
import com.fabianmarin.finanzas.domain.work.PayCycle
import com.fabianmarin.finanzas.domain.work.UpcomingExpenses
import com.fabianmarin.finanzas.domain.work.WorkCalendar
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/** Balance de la semana en curso, que va del día en que pagan al día antes del siguiente pago. */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class WeekBalanceRepository @Inject constructor(
    private val workRepository: WorkRepository,
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val recurringRepository: RecurringTransactionRepository,
) {

    fun observe(today: LocalDate): Flow<WeekBalance> = workRepository.observeProfile()
        .map { profile -> WorkCalendar.currentPayCycle(today, profile?.payDay) }
        .distinctUntilChanged()
        .flatMapLatest(::observe)

    private fun observe(cycle: PayCycle): Flow<WeekBalance> {
        val sums = combine(
            accountRepository.observeTotalBalanceBefore(cycle.start),
            transactionRepository.observeSum(TransactionType.INCOME, cycle.start, cycle.end),
            transactionRepository.observeSum(TransactionType.EXPENSE, cycle.start, cycle.end),
            ::Triple,
        )
        return combine(
            sums,
            scheduledPaymentRepository.observePending(),
            recurringRepository.observeAll(),
        ) { (carriedOver, income, spent), payments, recurring ->
            WeekBalance(
                cycle = cycle,
                carriedOverCents = carriedOver,
                incomeCents = income,
                spentCents = spent,
                upcoming = UpcomingExpenses.between(payments, recurring, cycle.start, cycle.end),
            )
        }
    }
}
