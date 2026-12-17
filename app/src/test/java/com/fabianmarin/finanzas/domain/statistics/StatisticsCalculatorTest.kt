package com.fabianmarin.finanzas.domain.statistics

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatisticsCalculatorTest {

    private val food = Category(1, "Alimentación", "restaurant", 0, TransactionType.EXPENSE)
    private val transport = Category(2, "Transporte", "car", 0, TransactionType.EXPENSE)
    private val salary = Category(3, "Salario", "payments", 0, TransactionType.INCOME)

    private var nextId = 1L
    private fun tx(cents: Long, category: Category, date: LocalDate) =
        Transaction(nextId++, cents, category.type, category, "", date)

    private val december = YearMonth.of(2026, 12)

    @Test
    fun `calcula totales, ahorro y porciones del mes`() {
        val transactions = listOf(
            tx(4_000_000_00, salary, LocalDate.of(2026, 12, 1)),
            tx(600_000_00, food, LocalDate.of(2026, 12, 5)),
            tx(200_000_00, food, LocalDate.of(2026, 12, 9)),
            tx(200_000_00, transport, LocalDate.of(2026, 12, 10)),
            tx(999_000_00, food, LocalDate.of(2026, 11, 10)),
        )

        val stats = StatisticsCalculator.compute(
            transactions,
            december,
            TransactionType.EXPENSE,
            today = LocalDate.of(2026, 12, 20),
        )

        assertEquals(4_000_000_00L, stats.incomeCents)
        assertEquals(1_000_000_00L, stats.expenseCents)
        assertEquals(3_000_000_00L, stats.savingsCents)
        assertEquals(0.75f, stats.savingsRate)
        assertEquals(listOf(food, transport), stats.slices.map { it.category })
        assertEquals(0.8f, stats.slices[0].share)
        assertEquals(50_000_00L, stats.dailyAverageExpenseCents)
        assertEquals(600_000_00L, stats.largestExpense?.amountCents)
        assertEquals(4, stats.transactionCount)
    }

    @Test
    fun `historial incluye los ultimos seis meses en orden`() {
        val transactions = listOf(
            tx(100_00, food, LocalDate.of(2026, 7, 3)),
            tx(300_00, salary, LocalDate.of(2026, 12, 3)),
        )

        val history = StatisticsCalculator.compute(transactions, december, TransactionType.EXPENSE).history

        assertEquals((7..12).map { YearMonth.of(2026, it) }, history.map { it.month })
        assertEquals(100_00L, history.first().expenseCents)
        assertEquals(300_00L, history.last().incomeCents)
    }

    @Test
    fun `mes sin movimientos devuelve valores en cero`() {
        val stats = StatisticsCalculator.compute(emptyList(), december, TransactionType.EXPENSE)
        assertEquals(0L, stats.expenseCents)
        assertEquals(0f, stats.savingsRate)
        assertNull(stats.largestExpense)
    }
}
