package com.fabianmarin.finanzas.domain.debts

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtRemindersTest {

    private val today = LocalDate.of(2026, 12, 18)
    private val format: (Long) -> String = { "$" + it / 100 }

    private fun debt(id: Long, direction: DebtDirection, due: LocalDate?, paid: Long = 0, note: String = "") =
        Debt(id, "Pedro Gómez", direction, 50_000_00, paid, today.minusDays(10), due, note)

    @Test
    fun `avisa lo que me deben vencido u hoy y lo que debo hoy o manana`() {
        val reminders = DebtReminders.compose(
            listOf(
                debt(1, DebtDirection.OWED_TO_ME, today),
                debt(2, DebtDirection.OWED_TO_ME, today.minusDays(3), paid = 20_000_00),
                debt(3, DebtDirection.OWED_TO_ME, today.plusDays(2)),
                debt(4, DebtDirection.I_OWE, today.plusDays(1)),
                debt(5, DebtDirection.I_OWE, today.plusDays(5)),
                debt(6, DebtDirection.OWED_TO_ME, today.minusDays(1), paid = 50_000_00),
                debt(7, DebtDirection.OWED_TO_ME, null),
            ),
            today,
            format,
        )
        assertEquals(listOf(1L, 2L, 4L), reminders.map { it.debtId })
        assertEquals("Hoy te paga Pedro Gómez", reminders[0].title)
        assertEquals("Pedro Gómez te debe $30000", reminders[1].title)
        assertEquals("Se venció hace 3 días. Cóbrale por WhatsApp.", reminders[1].text)
        assertTrue(reminders[1].canCollect)
        assertEquals("Mañana le pagas a Pedro Gómez", reminders[2].title)
    }

    @Test
    fun `el mensaje para cobrar es amable y dice cuanto falta`() {
        val message = DebtReminders.collectMessage(
            debt(1, DebtDirection.OWED_TO_ME, LocalDate.of(2026, 12, 15), paid = 10_000_00, note = "el almuerzo"),
            today,
            format,
        )
        assertEquals(
            "Hola Pedro, ¿cómo vas? Te recuerdo los $40000 de el almuerzo que quedaron pendientes (quedamos para el 15 de diciembre). Quedo atento, gracias 🙌",
            message,
        )
    }
}
