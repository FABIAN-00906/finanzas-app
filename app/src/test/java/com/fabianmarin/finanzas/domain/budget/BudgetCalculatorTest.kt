package com.fabianmarin.finanzas.domain.budget

import com.fabianmarin.finanzas.domain.model.Budget
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetCalculatorTest {

    private val food = Category(1, "Alimentación", "restaurant", 0, TransactionType.EXPENSE)
    private val transport = Category(2, "Transporte", "car", 0, TransactionType.EXPENSE)
    private val entertainment = Category(3, "Entretenimiento", "movie", 0, TransactionType.EXPENSE)
    private val categories = listOf(food, transport, entertainment)

    @Test
    fun `calcula el avance y ordena por proporcion gastada`() {
        val budgets = listOf(
            Budget(10, food.id, 202612, 500_000_00),
            Budget(11, transport.id, 202612, 200_000_00),
            Budget(12, entertainment.id, 202612, 100_000_00),
        )
        val totals = listOf(
            CategoryTotal(food, 250_000_00),
            CategoryTotal(transport, 180_000_00),
            CategoryTotal(entertainment, 130_000_00),
        )

        val result = BudgetCalculator.progress(budgets, categories, totals)

        assertEquals(listOf(entertainment, transport, food), result.map { it.category })
        assertEquals(BudgetStatus.EXCEEDED, result[0].status)
        assertEquals(BudgetStatus.WARNING, result[1].status)
        assertEquals(BudgetStatus.ON_TRACK, result[2].status)
        assertEquals(-30_000_00L, result[0].remainingCents)
    }

    @Test
    fun `presupuesto sin gastos tiene avance cero`() {
        val result = BudgetCalculator.progress(listOf(Budget(1, food.id, 202612, 100_00)), categories, emptyList())
        assertEquals(0L, result.single().spentCents)
        assertEquals(0f, result.single().ratio)
    }

    @Test
    fun `resumen calcula ingresos sin asignar y disponible`() {
        val progress = listOf(
            BudgetProgress(1, food, limitCents = 600_000_00, spentCents = 200_000_00),
            BudgetProgress(2, transport, limitCents = 200_000_00, spentCents = 100_000_00),
        )
        val summary = BudgetCalculator.summary(progress, incomeCents = 2_000_000_00, totalExpenseCents = 450_000_00)

        assertEquals(800_000_00L, summary.budgetedCents)
        assertEquals(1_200_000_00L, summary.unassignedCents)
        assertEquals(1_550_000_00L, summary.availableCents)
        assertEquals(0.375f, summary.ratio)
    }
}
