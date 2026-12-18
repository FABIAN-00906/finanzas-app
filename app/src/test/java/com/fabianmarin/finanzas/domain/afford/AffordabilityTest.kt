package com.fabianmarin.finanzas.domain.afford

import com.fabianmarin.finanzas.domain.model.SpendingPlan
import com.fabianmarin.finanzas.domain.plan.PlanCalculator
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AffordabilityTest {

    private val format: (Long) -> String = { "$" + it / 100 }
    private val today = LocalDate.of(2026, 12, 18)

    @Test
    fun `alcanza y quedan cubiertos los pagos`() {
        val result = Affordability.check(100_000_00, 1_000_000_00, 600_000_00, plan = null, format)
        assertEquals(AffordVerdict.YES, result.verdict)
        assertEquals(900_000_00L, result.leftCents)
        assertEquals(300_000_00L, result.leftAfterPaymentsCents)
        assertNull(result.newDailyCents)
        assertEquals(
            listOf("Te quedarían $900000 en tus cuentas.", "Después de los pagos del mes ($600000) te sobrarían $300000."),
            result.details,
        )
    }

    @Test
    fun `queda justo si no alcanza para los pagos o se pasa del plan`() {
        assertEquals(AffordVerdict.TIGHT, Affordability.check(500_000_00, 1_000_000_00, 600_000_00, null, format).verdict)

        val plan = PlanCalculator.progress(
            SpendingPlan(1, "Plata de la semana", 350_000_00, today, today.plusDays(6)),
            spentCents = 0,
            spentTodayCents = 0,
            today = today,
        )
        val fits = Affordability.check(70_000_00, 1_000_000_00, 0, plan, format)
        assertEquals(AffordVerdict.YES, fits.verdict)
        assertEquals(40_000_00L, fits.newDailyCents)
        assertEquals("En Plata de la semana podrías gastar $40000 al día por 7 días.", fits.details.last())

        val over = Affordability.check(400_000_00, 1_000_000_00, 0, plan, format)
        assertEquals(AffordVerdict.TIGHT, over.verdict)
        assertEquals("Te pasarías de Plata de la semana por $50000.", over.details.last())
    }

    @Test
    fun `no alcanza si es mas de lo que hay`() {
        val result = Affordability.check(300_000_00, 200_000_00, 0, null, format)
        assertEquals(AffordVerdict.NO, result.verdict)
        assertEquals("No te alcanza: te faltan $100000", result.headline)
    }
}
