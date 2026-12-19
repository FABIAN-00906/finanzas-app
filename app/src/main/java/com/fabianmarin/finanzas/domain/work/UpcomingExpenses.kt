package com.fabianmarin.finanzas.domain.work

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.PaymentScheduleCalculator
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import com.fabianmarin.finanzas.domain.recurring.RecurringTransaction
import java.time.LocalDate

/** Un gasto que todavía no se ha hecho pero que ya se sabe que viene. */
data class UpcomingExpense(val name: String, val amountCents: Long, val date: LocalDate, val category: Category, val source: Source) {
    enum class Source { PAYMENT, RECURRING }
}

/** Gastos de un periodo: lo que ya se gastó y lo que falta por pagar. */
data class PeriodExpenses(val spentCents: Long, val upcoming: List<UpcomingExpense>) {
    val upcomingCents: Long get() = upcoming.sumOf { it.amountCents }
    val totalCents: Long get() = spentCents + upcomingCents
}

/**
 * Lo que se gana en un periodo frente a lo que se gasta en él. En una semana los gastos son los del
 * [cycle] que tiene que cubrir su pago; en el mes, los del mes.
 */
data class WorkOutlook(val period: WorkPeriod, val expenses: PeriodExpenses, val cycle: PayCycle? = null) {
    /** Lo que quedaría si se cumple lo planeado y se pagan los gastos que vienen. */
    val leftoverCents: Long get() = period.totalCents - expenses.totalCents
}

object UpcomingExpenses {

    /**
     * Pagos agendados pendientes y gastos fijos que caen entre [from] y [to] (incluidos).
     * Los pagos vencidos dentro del rango se incluyen porque todavía no se han pagado; los gastos
     * fijos solo desde su próxima fecha, porque los anteriores ya quedaron registrados.
     */
    fun between(
        payments: List<ScheduledPayment>,
        recurring: List<RecurringTransaction>,
        from: LocalDate,
        to: LocalDate,
    ): List<UpcomingExpense> {
        val fromPayments = payments.flatMap { payment ->
            // occurrences() siempre incluye el vencimiento actual, aunque caiga después de [to].
            PaymentScheduleCalculator.occurrences(payment, to)
                .filter { !it.isBefore(from) && !it.isAfter(to) }
                .map { UpcomingExpense(payment.name, payment.amountCents, it, payment.category, UpcomingExpense.Source.PAYMENT) }
        }
        val fromRecurring = recurring
            .filter { it.active && it.type == TransactionType.EXPENSE }
            .flatMap { item -> item.datesUntil(to).filter { !it.isBefore(from) }.map { item.toExpense(it) } }
        return (fromPayments + fromRecurring).sortedWith(compareBy({ it.date }, { it.name }))
    }

    private fun RecurringTransaction.datesUntil(to: LocalDate): List<LocalDate> =
        generateSequence(nextDate) { recurrence.next(it, anchorDay) }
            .takeWhile { !it.isAfter(to) }
            .toList()

    private fun RecurringTransaction.toExpense(date: LocalDate) =
        UpcomingExpense(name, amountCents, date, category, UpcomingExpense.Source.RECURRING)
}
