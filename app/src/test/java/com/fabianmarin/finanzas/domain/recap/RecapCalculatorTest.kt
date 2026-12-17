package com.fabianmarin.finanzas.domain.recap

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecapCalculatorTest {

    private val food = Category(1, "Alimentación", "restaurant", 0, TransactionType.EXPENSE)
    private val transport = Category(2, "Transporte", "car", 0, TransactionType.EXPENSE)
    private val salary = Category(3, "Salario", "payments", 0, TransactionType.INCOME)
    private var nextId = 1L

    private fun tx(cents: Long, category: Category, day: Int = 1) =
        Transaction(nextId++, cents, category.type, category, "", LocalDate.of(2026, 12, day))

    @Test
    fun `resume gastos, categoria principal y comparacion`() {
        val current = listOf(
            tx(600_000_00, food, 3),
            tx(200_000_00, transport, 1),
            tx(2_000_000_00, salary, 1),
        )
        val previous = listOf(tx(500_000_00, food))

        val report = RecapCalculator.compute(current, previous, RecapPeriod.MONTH)

        assertEquals(800_000_00L, report.totalExpenseCents)
        assertEquals(listOf(transport, food), report.expenses.map { it.category })
        assertEquals(food, report.topCategory?.category)
        assertEquals(0.75f, report.topCategoryShare)
        assertEquals(0.6f, report.changeVsPrevious!!, 0.0001f)
        assertEquals(600_000_00L, report.biggestExpense?.amountCents)
        assertTrue(report.advice.any { it.title.contains("Alimentación") })
        assertTrue(report.advice.any { it.title.startsWith("Gastaste más") })
    }

    @Test
    fun `periodo sin gastos da un consejo de celebracion`() {
        val report = RecapCalculator.compute(emptyList(), emptyList(), RecapPeriod.DAY)
        assertEquals("¡Día sin gastos!", report.advice.single().title)
        assertNull(report.changeVsPrevious)
    }

    @Test
    fun `detecta cuando se gasta mas de lo que entra`() {
        val report = RecapCalculator.compute(
            listOf(tx(100_000_00, salary), tx(150_000_00, food)),
            emptyList(),
            RecapPeriod.MONTH,
        )
        assertEquals("Gastaste más de lo que entró", report.advice.first().title)
    }

    @Test
    fun `detecta gastos hormiga`() {
        val report = RecapCalculator.compute(
            listOf(tx(8_000_00, food), tx(5_000_00, food), tx(6_000_00, transport), tx(30_000_00, transport)),
            emptyList(),
            RecapPeriod.DAY,
        )
        assertEquals(19_000_00L, report.smallExpensesCents)
        assertTrue(report.advice.any { it.emoji == "🐜" })
    }

    @Test
    fun `nunca da mas de tres consejos`() {
        val report = RecapCalculator.compute(
            listOf(tx(100_000_00, salary), tx(1_000_00, food), tx(2_000_00, food), tx(3_000_00, food), tx(500_000_00, food)),
            listOf(tx(10_000_00, food)),
            RecapPeriod.MONTH,
        )
        assertTrue(report.advice.size <= 3)
    }
}
