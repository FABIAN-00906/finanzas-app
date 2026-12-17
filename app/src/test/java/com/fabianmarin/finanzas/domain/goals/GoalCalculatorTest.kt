package com.fabianmarin.finanzas.domain.goals

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GoalCalculatorTest {

    private val created = LocalDate.of(2026, 1, 1)

    private fun goal(saved: Long, target: Long = 1_200_000_00, deadline: LocalDate? = LocalDate.of(2027, 1, 1)) =
        SavingsGoal(1, "Viaje", "travel", 0xFF6366F1, target, saved, deadline, created)

    @Test
    fun `una meta completa no pide más ahorro`() {
        val result = GoalCalculator.progress(goal(saved = 1_300_000_00), LocalDate.of(2026, 6, 1))
        assertEquals(GoalStatus.COMPLETED, result.status)
        assertEquals(1f, result.fraction)
        assertEquals(0L, result.remainingCents)
        assertNull(result.monthlySuggestionCents)
    }

    @Test
    fun `sin fecha solo muestra el progreso`() {
        val result = GoalCalculator.progress(goal(saved = 300_000_00, deadline = null), LocalDate.of(2026, 6, 1))
        assertEquals(GoalStatus.NO_DEADLINE, result.status)
        assertEquals(0.25f, result.fraction)
        assertEquals(900_000_00L, result.remainingCents)
    }

    @Test
    fun `reparte lo que falta en los meses que quedan`() {
        // Del 1 de julio al 1 de enero quedan 6 meses y faltan 600 mil.
        val result = GoalCalculator.progress(goal(saved = 600_000_00), LocalDate.of(2026, 7, 1))
        assertEquals(6L, result.monthsLeft)
        assertEquals(100_000_00L, result.monthlySuggestionCents)
        assertEquals(GoalStatus.ON_TRACK, result.status)
    }

    @Test
    fun `va atrasada si ahorró menos de lo que lleva de plazo`() {
        val result = GoalCalculator.progress(goal(saved = 100_000_00), LocalDate.of(2026, 7, 1))
        assertEquals(GoalStatus.BEHIND, result.status)
        assertEquals(183_333_34L, result.monthlySuggestionCents)
    }

    @Test
    fun `si la fecha pasó queda vencida`() {
        val result = GoalCalculator.progress(goal(saved = 100_000_00), LocalDate.of(2027, 1, 2))
        assertEquals(GoalStatus.OVERDUE, result.status)
        assertNull(result.monthlySuggestionCents)
    }

    @Test
    fun `los retiros no dejan el progreso negativo`() {
        val result = GoalCalculator.progress(goal(saved = -50_000_00, deadline = null), created)
        assertEquals(0f, result.fraction)
        assertEquals(1_200_000_00L, result.remainingCents)
    }

    @Test
    fun `unos pocos días cuentan como un mes`() {
        assertEquals(1L, GoalCalculator.monthsBetween(LocalDate.of(2026, 12, 17), LocalDate.of(2026, 12, 24)))
        assertEquals(2L, GoalCalculator.monthsBetween(LocalDate.of(2026, 12, 17), LocalDate.of(2027, 1, 20)))
        assertEquals(1L, GoalCalculator.monthsBetween(LocalDate.of(2026, 12, 17), LocalDate.of(2027, 1, 17)))
    }
}
