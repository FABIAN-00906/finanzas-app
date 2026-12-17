package com.fabianmarin.finanzas.domain.statistics

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth

/** Totales de un mes para el gráfico de evolución. */
data class MonthTotals(
    val month: YearMonth,
    val incomeCents: Long,
    val expenseCents: Long,
)

/** Porción de un gráfico circular. */
data class CategorySlice(
    val category: Category,
    val totalCents: Long,
    val share: Float,
)

data class Statistics(
    val incomeCents: Long,
    val expenseCents: Long,
    val slices: List<CategorySlice>,
    val history: List<MonthTotals>,
    val dailyAverageExpenseCents: Long,
    val largestExpense: Transaction?,
    val transactionCount: Int,
) {
    val savingsCents: Long get() = incomeCents - expenseCents

    /** Porcentaje de los ingresos que se ahorró (puede ser negativo). */
    val savingsRate: Float get() = if (incomeCents > 0) savingsCents.toFloat() / incomeCents else 0f
}

object StatisticsCalculator {

    /**
     * Calcula las estadísticas del [month] a partir de los movimientos de los últimos [historyMonths] meses.
     * [sliceType] define si el gráfico circular muestra gastos o ingresos por categoría.
     */
    fun compute(
        transactions: List<Transaction>,
        month: YearMonth,
        sliceType: TransactionType,
        historyMonths: Int = 6,
        today: LocalDate = LocalDate.now(),
    ): Statistics {
        val byMonth = transactions.groupBy { YearMonth.from(it.date) }
        val current = byMonth[month].orEmpty()
        val income = current.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
        val expenses = current.filter { it.type == TransactionType.EXPENSE }
        val expense = expenses.sumOf { it.amountCents }

        val sliceSource = current.filter { it.type == sliceType }
        val sliceTotal = sliceSource.sumOf { it.amountCents }
        val slices = sliceSource
            .groupBy { it.category.id }
            .map { (_, items) ->
                val total = items.sumOf { it.amountCents }
                CategorySlice(items.first().category, total, if (sliceTotal > 0) total.toFloat() / sliceTotal else 0f)
            }
            .sortedByDescending { it.totalCents }

        val history = (historyMonths - 1 downTo 0).map { offset ->
            val m = month.minusMonths(offset.toLong())
            val items = byMonth[m].orEmpty()
            MonthTotals(
                month = m,
                incomeCents = items.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                expenseCents = items.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
            )
        }

        // En el mes en curso se promedia sobre los días transcurridos; en meses pasados, sobre todo el mes.
        val elapsedDays = when {
            month == YearMonth.from(today) -> today.dayOfMonth
            month.isAfter(YearMonth.from(today)) -> 1
            else -> month.lengthOfMonth()
        }

        return Statistics(
            incomeCents = income,
            expenseCents = expense,
            slices = slices,
            history = history,
            dailyAverageExpenseCents = expense / elapsedDays,
            largestExpense = expenses.maxByOrNull { it.amountCents },
            transactionCount = current.size,
        )
    }
}
