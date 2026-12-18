package com.fabianmarin.finanzas.domain.streak

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AntStreakCalculatorTest {

    private val today = LocalDate.of(2026, 12, 18)
    private val food = Category(1, "Alimentación", "restaurant", 0, TransactionType.EXPENSE)
    private val salary = Category(2, "Salario", "work", 0, TransactionType.INCOME)

    private fun expense(daysAgo: Long, pesos: Long) =
        Transaction(daysAgo, pesos * 100, TransactionType.EXPENSE, food, "", today.minusDays(daysAgo))

    @Test
    fun cuentaLosDiasDesdeElUltimoGastoHormiga() {
        val streak = AntStreakCalculator.compute(
            listOf(expense(10, 5_000), expense(6, 8_000), expense(3, 150_000)),
            today,
        )
        // El último gasto hormiga fue hace 6 días; el de $150.000 no cuenta como hormiga.
        assertEquals(6, streak.currentDays)
        assertEquals(6, streak.bestDays)
        assertFalse(streak.brokenToday)
        assertEquals("¡Tu mejor racha! Sigue así", streak.message)
    }

    @Test
    fun unGastoHormigaHoyReiniciaLaRacha() {
        val streak = AntStreakCalculator.compute(listOf(expense(5, 3_000), expense(0, 4_000)), today)
        assertEquals(0, streak.currentDays)
        assertEquals(4, streak.bestDays)
        assertTrue(streak.brokenToday)
    }

    @Test
    fun sinGastosHormigaCuentaDesdeElPrimerMovimiento() {
        val income = Transaction(1, 400_000_00, TransactionType.INCOME, salary, "", today.minusDays(4))
        assertEquals(5, AntStreakCalculator.compute(listOf(income), today).currentDays)
        assertEquals(0, AntStreakCalculator.compute(emptyList(), today).currentDays)
    }
}
