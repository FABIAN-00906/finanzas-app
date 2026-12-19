package com.fabianmarin.finanzas.domain.plan

import com.fabianmarin.finanzas.domain.model.SpendingPlan
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanCalculatorTest {

    // $ 1.000.000 del 1 al 30 de diciembre (30 días).
    private val plan = SpendingPlan(
        id = 1,
        name = "Diciembre",
        amountCents = 1_000_000_00,
        startDate = LocalDate.of(2026, 12, 1),
        endDate = LocalDate.of(2026, 12, 30),
    )

    @Test
    fun `primer dia sin gastos reparte el monto entre todos los dias`() {
        val progress = PlanCalculator.progress(plan, spentCents = 0, spentTodayCents = 0, today = plan.startDate)

        assertEquals(30, progress.totalDays)
        assertEquals(1, progress.elapsedDays)
        assertEquals(30, progress.remainingDays)
        assertEquals(33_333_33L, progress.dailyAllowanceCents)
        assertEquals(PlanStatus.ON_TRACK, progress.status)
        assertNull(progress.runOutDate)
    }

    @Test
    fun `recalcula lo diario segun lo que queda y los dias restantes`() {
        // Día 11: se gastaron $ 400.000 antes de hoy y $ 20.000 hoy.
        val progress = PlanCalculator.progress(
            plan,
            spentCents = 420_000_00,
            spentTodayCents = 20_000_00,
            today = LocalDate.of(2026, 12, 11),
        )

        assertEquals(11, progress.elapsedDays)
        assertEquals(20, progress.remainingDays)
        assertEquals(30_000_00L, progress.dailyAllowanceCents) // 600.000 / 20
        assertEquals(10_000_00L, progress.leftTodayCents)
        assertEquals(580_000_00L, progress.remainingCents)
        assertEquals(PlanStatus.CAREFUL, progress.status) // ideal: 33.333 x 11 = 366.663
    }

    @Test
    fun `estima cuando se acaba la plata al ritmo actual`() {
        // 10 días gastando $ 50.000 diarios -> el millón alcanza hasta el día 20.
        val progress = PlanCalculator.progress(
            plan,
            spentCents = 500_000_00,
            spentTodayCents = 0,
            today = LocalDate.of(2026, 12, 10),
        )

        assertEquals(LocalDate.of(2026, 12, 20), progress.runOutDate)
    }

    @Test
    fun `plan agotado`() {
        val progress = PlanCalculator.progress(
            plan,
            spentCents = 1_100_000_00,
            spentTodayCents = 0,
            today = LocalDate.of(2026, 12, 20),
        )

        assertEquals(PlanStatus.OVER, progress.status)
        assertEquals(0L, progress.dailyAllowanceCents)
        assertEquals(-100_000_00L, progress.remainingCents)
    }

    @Test
    fun `los pagos que caen dentro del plan quedan apartados del dia a dia`() {
        // $ 400.000 de sábado a viernes con un arriendo de $ 190.000 el lunes que todavía no se paga.
        val week = SpendingPlan(2, "Plata de la semana", 400_000_00, LocalDate.of(2026, 12, 19), LocalDate.of(2026, 12, 25))
        val progress = PlanCalculator.progress(
            week,
            spentCents = 0,
            spentTodayCents = 0,
            today = week.startDate,
            committedCents = 190_000_00,
            reservedCents = 190_000_00,
        )

        assertEquals(210_000_00L, progress.budgetCents)
        assertEquals(210_000_00L, progress.remainingCents)
        assertEquals(30_000_00L, progress.dailyAllowanceCents)
        assertEquals(PlanStatus.ON_TRACK, progress.status)
    }

    @Test
    fun `si los pagos se comen el plan no queda nada para el dia a dia`() {
        val progress = PlanCalculator.progress(
            plan,
            spentCents = 0,
            spentTodayCents = 0,
            today = plan.startDate,
            committedCents = 1_200_000_00,
            reservedCents = 1_200_000_00,
        )

        assertEquals(0L, progress.budgetCents)
        assertEquals(0L, progress.dailyAllowanceCents)
        assertEquals(PlanStatus.OVER, progress.status)
    }
}
