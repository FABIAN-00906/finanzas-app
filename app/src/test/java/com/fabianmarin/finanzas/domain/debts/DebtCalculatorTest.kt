package com.fabianmarin.finanzas.domain.debts

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtCalculatorTest {

    private val today = LocalDate.of(2026, 12, 18)

    private fun debt(id: Long, amount: Long, paid: Long = 0, direction: DebtDirection = DebtDirection.OWED_TO_ME, due: LocalDate? = null) =
        Debt(id, "Persona $id", direction, amount, paid, today.minusDays(10), due, "")

    @Test
    fun `lo que falta y el avance`() {
        val debt = debt(1, 100_000_00, paid = 40_000_00)
        assertEquals(60_000_00L, debt.remainingCents)
        assertEquals(0.4f, debt.fraction, 0.001f)
        assertFalse(debt.isSettled)
        assertTrue(debt(2, 100, paid = 100).isSettled)
    }

    @Test
    fun `estado segun la fecha en que quedaron de pagar`() {
        assertEquals(DebtStatus.OVERDUE, DebtCalculator.status(debt(1, 100, due = today.minusDays(1)), today))
        assertEquals(DebtStatus.DUE_SOON, DebtCalculator.status(debt(2, 100, due = today.plusDays(3)), today))
        assertEquals(DebtStatus.PENDING, DebtCalculator.status(debt(3, 100, due = today.plusDays(10)), today))
        assertEquals(DebtStatus.PENDING, DebtCalculator.status(debt(4, 100), today))
        assertEquals(DebtStatus.SETTLED, DebtCalculator.status(debt(5, 100, paid = 100, due = today.minusDays(5)), today))
    }

    @Test
    fun `resumen sin contar las saldadas`() {
        val summary = DebtCalculator.summary(
            listOf(
                debt(1, 100_000_00, paid = 20_000_00),
                debt(2, 50_000_00, direction = DebtDirection.I_OWE),
                debt(3, 30_000_00, paid = 30_000_00),
            ),
        )
        assertEquals(80_000_00L, summary.owedToMeCents)
        assertEquals(50_000_00L, summary.iOweCents)
        assertEquals(30_000_00L, summary.netCents)
        assertEquals(2, summary.pendingCount)
    }

    @Test
    fun `orden vencidas primero y saldadas al final`() {
        val sorted = DebtCalculator.sorted(
            listOf(
                debt(1, 100, paid = 100),
                debt(2, 100, due = today.plusDays(5)),
                debt(3, 100, due = today.minusDays(2)),
                debt(4, 100),
            ),
            today,
        )
        assertEquals(listOf(3L, 2L, 4L, 1L), sorted.map { it.id })
    }

    @Test
    fun `un abono no puede pasar de lo que falta`() {
        val debt = debt(1, 100_000_00, paid = 70_000_00)
        assertTrue(DebtCalculator.isValidPayment(debt, 30_000_00))
        assertFalse(DebtCalculator.isValidPayment(debt, 30_000_01))
        assertFalse(DebtCalculator.isValidPayment(debt, 0))
    }
}
