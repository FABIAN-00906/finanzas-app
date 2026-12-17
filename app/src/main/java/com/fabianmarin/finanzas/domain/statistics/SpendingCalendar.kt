package com.fabianmarin.finanzas.domain.statistics

import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Gasto de un día del calendario. [intensity] va de 0 (nada) a 1 (el día de más gasto del mes). */
data class DaySpending(
    val date: LocalDate,
    val expenseCents: Long,
    val count: Int,
    val intensity: Float,
)

data class SpendingCalendar(
    val month: YearMonth,
    /** Casillas vacías antes del día 1 para que la semana empiece en lunes. */
    val leadingBlanks: Int,
    val days: List<DaySpending>,
) {
    val maxDay: DaySpending? get() = days.filter { it.expenseCents > 0 }.maxByOrNull { it.expenseCents }

    /** Días del mes sin ningún gasto. */
    val daysWithoutSpending: Int get() = days.count { it.expenseCents == 0L }
}

object SpendingCalendarCalculator {

    fun compute(transactions: List<Transaction>, month: YearMonth): SpendingCalendar {
        val expensesByDay = transactions
            .filter { it.type == TransactionType.EXPENSE && YearMonth.from(it.date) == month }
            .groupBy { it.date }
        val max = expensesByDay.values.maxOfOrNull { items -> items.sumOf { it.amountCents } } ?: 0L
        val days = (1..month.lengthOfMonth()).map { day ->
            val date = month.atDay(day)
            val items = expensesByDay[date].orEmpty()
            val total = items.sumOf { it.amountCents }
            DaySpending(date, total, items.size, if (max > 0) total.toFloat() / max else 0f)
        }
        val leadingBlanks = month.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value
        return SpendingCalendar(month, leadingBlanks, days)
    }
}
