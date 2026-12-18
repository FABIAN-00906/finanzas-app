package com.fabianmarin.finanzas.domain.budget

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetAlertsTest {

    private val month = YearMonth.of(2026, 12)
    private val food = Category(1, "Alimentación", "restaurant", 0, TransactionType.EXPENSE)
    private val transport = Category(2, "Transporte", "car", 0, TransactionType.EXPENSE)
    private val movies = Category(3, "Entretenimiento", "movie", 0, TransactionType.EXPENSE)
    private val format: (Long) -> String = { "$" + it / 100 }

    private fun progress(category: Category, spent: Long) = BudgetProgress(category.id, category, 100_000_00, spent)

    @Test
    fun `avisa al 80 por ciento y al pasarse, sin repetir`() {
        val budgets = listOf(progress(food, 85_000_00), progress(transport, 120_000_00), progress(movies, 10_000_00))
        val alerts = BudgetAlerts.pending(budgets, month, emptySet(), format)

        assertEquals(2, alerts.size)
        val (warningKey, warning) = alerts.first { it.second.categoryId == 1L }
        assertEquals("⚠️ Vas en el 85% de Alimentación", warning.title)
        assertEquals("Te quedan $15000 de $100000 para el resto del mes.", warning.text)
        val exceeded = alerts.first { it.second.categoryId == 2L }.second
        assertTrue(exceeded.exceeded)
        assertEquals("Llevas $120000 de $100000: $20000 por encima.", exceeded.text)

        val again = BudgetAlerts.pending(budgets, month, setOf(warningKey, alerts[1].first), format)
        assertTrue(again.isEmpty())
    }

    @Test
    fun `pasarse despues del aviso del 80 manda el segundo aviso`() {
        val sent = setOf(BudgetAlerts.key(month, food.id, exceeded = false))
        val alerts = BudgetAlerts.pending(listOf(progress(food, 101_000_00)), month, sent, format)
        assertEquals(1, alerts.size)
        assertTrue(alerts.single().second.exceeded)
        // El mes siguiente vuelve a avisar.
        assertEquals(1, BudgetAlerts.pending(listOf(progress(food, 90_000_00)), month.plusMonths(1), sent, format).size)
    }
}
