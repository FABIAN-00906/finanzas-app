package com.fabianmarin.finanzas.domain.widget

import com.fabianmarin.finanzas.domain.model.SpendingPlan
import com.fabianmarin.finanzas.domain.plan.PlanCalculator
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSummaryComposerTest {

    private val format: (Long) -> String = { "$" + (it / 100) }
    private val today = LocalDate.of(2026, 12, 17)
    private val plan = SpendingPlan(1, "Diciembre", 3_100_000_00, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31))

    @Test
    fun `con plan muestra lo que se puede gastar hoy`() {
        val progress = PlanCalculator.progress(plan, spentCents = 1_600_000_00, spentTodayCents = 0, today = today)
        val summary = WidgetSummaryComposer.compose(progress, totalBalanceCents = 0, spentTodayCents = 0, formatMoney = format)

        assertEquals("Hoy puedes gastar", summary.title)
        // Quedan 1.500.000 para 15 días: 100.000 por día.
        assertEquals(100_000_00L, summary.amountCents)
        assertEquals("Quedan 15 días de Diciembre", summary.subtitle)
        assertFalse(summary.isNegative)
    }

    @Test
    fun `si hoy se paso del plan lo avisa en negativo`() {
        val progress = PlanCalculator.progress(plan, spentCents = 1_750_000_00, spentTodayCents = 150_000_00, today = today)
        val summary = WidgetSummaryComposer.compose(progress, totalBalanceCents = 0, spentTodayCents = 150_000_00, formatMoney = format)

        assertEquals(-50_000_00L, summary.amountCents)
        assertTrue(summary.isNegative)
        assertTrue(summary.subtitle.startsWith("Te pasaste hoy"))
    }

    @Test
    fun `sin plan muestra la plata disponible y lo gastado hoy`() {
        val summary = WidgetSummaryComposer.compose(null, totalBalanceCents = 450_000_00, spentTodayCents = 12_000_00, formatMoney = format)

        assertEquals("Plata disponible", summary.title)
        assertEquals(450_000_00L, summary.amountCents)
        assertEquals("Hoy llevas $12000 en gastos", summary.subtitle)
    }

    @Test
    fun `sin plan y sin gastos hoy`() {
        val summary = WidgetSummaryComposer.compose(null, totalBalanceCents = -1, spentTodayCents = 0, formatMoney = format)
        assertEquals("Hoy no has registrado gastos", summary.subtitle)
        assertTrue(summary.isNegative)
    }
}
