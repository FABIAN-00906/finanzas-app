package com.fabianmarin.finanzas.domain.summary

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WeeklySummaryComposerTest {

    private val format: (Long) -> String = { "$" + it / 100 }
    private val food = Category(1, "Alimentación", "restaurant", 0, TransactionType.EXPENSE)

    @Test
    fun `resume lo que entro, lo que salio y compara con la semana pasada`() {
        val message = WeeklySummaryComposer.compose(
            WeeklySummary(400_000_00, 250_000_00, 400_000_00, CategoryTotal(food, 90_000_00), previousExpenseCents = 300_000_00),
            format,
        )!!
        assertEquals("🎉 Esta semana te quedaron $150000", message.title)
        assertEquals(
            "Te hiciste $400000 trabajando, entraron $400000 y gastaste $250000, lo que más se llevó fue Alimentación ($90000), " +
                "$50000 menos que la semana pasada 👏.",
            message.text,
        )
    }

    @Test
    fun `una semana sin movimientos no avisa y una en rojo lo dice`() {
        assertNull(WeeklySummaryComposer.compose(WeeklySummary(0, 0, null, null, 0), format))
        val red = WeeklySummaryComposer.compose(WeeklySummary(100_000_00, 130_000_00, null, null, 0), format)!!
        assertEquals("Esta semana gastaste $30000 más de lo que entró", red.title)
        assertEquals("Entraron $100000 y gastaste $130000.", red.text)
    }
}
