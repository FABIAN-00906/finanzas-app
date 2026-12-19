package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.summary.ExpectedPay
import com.fabianmarin.finanzas.domain.summary.ReserveSplitter
import com.fabianmarin.finanzas.domain.summary.WeekBalance
import com.fabianmarin.finanzas.domain.work.DayMark
import com.fabianmarin.finanzas.domain.work.PayCycle
import com.fabianmarin.finanzas.domain.work.UpcomingExpenses
import com.fabianmarin.finanzas.domain.work.WorkCalendar
import com.fabianmarin.finanzas.domain.work.WorkPayment
import com.fabianmarin.finanzas.domain.work.WorkProfile
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest

/**
 * Balance de la semana en curso, que va del día en que pagan al día antes del siguiente pago.
 * Los gastos agendados de las próximas semanas se reparten entre los pagos que llegan antes de que venzan.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class WeekBalanceRepository @Inject constructor(
    private val workRepository: WorkRepository,
    private val accountRepository: AccountRepository,
    private val transactionRepository: TransactionRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val recurringRepository: RecurringTransactionRepository,
) {

    fun observe(today: LocalDate): Flow<WeekBalance> = workRepository.observeProfile().flatMapLatest { profile ->
        observe(profile, WorkCalendar.currentPayCycle(today, profile?.payDay), today)
    }

    private fun observe(profile: WorkProfile?, current: PayCycle, today: LocalDate): Flow<WeekBalance> {
        val cycles = WorkCalendar.payCyclesFrom(current, current.start.plusDays(HORIZON_DAYS))
        val horizonEnd = cycles.last().end
        val paidWeeks = cycles.map { WorkCalendar.weekPaidIn(it, profile?.payDay) }

        val sums = combine(
            accountRepository.observeTotalBalanceBefore(current.start),
            transactionRepository.observeSum(TransactionType.INCOME, current.start, current.end),
            transactionRepository.observeSum(TransactionType.EXPENSE, current.start, current.end),
            ::Triple,
        )
        val pays = combine(
            workRepository.observeMarks(paidWeeks.first(), paidWeeks.last().plusDays(6)),
            workRepository.observePayments(paidWeeks.first(), paidWeeks.last()),
        ) { marks, payments -> expectedPays(profile, cycles, paidWeeks, marks, payments, today) }

        return combine(
            sums,
            pays,
            scheduledPaymentRepository.observePending(),
            recurringRepository.observeAll(),
        ) { (carriedOver, income, spent), expected, payments, recurring ->
            WeekBalance(
                cycle = current,
                carriedOverCents = carriedOver,
                incomeCents = income,
                spentCents = spent,
                reserved = ReserveSplitter.split(UpcomingExpenses.between(payments, recurring, current.start, horizonEnd), expected),
            )
        }
    }

    /** Lo que llega en cada ciclo: el pago registrado o lo que se calcula ganar en la semana que se paga. */
    private fun expectedPays(
        profile: WorkProfile?,
        cycles: List<PayCycle>,
        paidWeeks: List<LocalDate>,
        marks: Map<LocalDate, DayMark>,
        payments: List<WorkPayment>,
        today: LocalDate,
    ): List<ExpectedPay> {
        val paid = payments.associate { it.weekStart to it.amountCents }
        val settings = profile?.settings?.takeIf { it.isConfigured }
        return cycles.zip(paidWeeks) { cycle, week ->
            val amount = paid[week] ?: settings?.let { WorkCalendar.week(week, it, marks, today).totalCents } ?: 0
            ExpectedPay(cycle, amount)
        }
    }

    private companion object {
        /** Se reparten los gastos de las próximas cinco semanas. */
        const val HORIZON_DAYS = 34L
    }
}
