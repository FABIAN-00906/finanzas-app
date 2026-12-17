package com.fabianmarin.finanzas.domain.reminders

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.SpendingPlan
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import com.fabianmarin.finanzas.domain.plan.PlanCalculator
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderComposerTest {

    private val today = LocalDate.of(2026, 12, 17)
    private val category = Category(1, "Vivienda", "home", 0xFF6366F1, TransactionType.EXPENSE)

    private fun payment(id: Long, amountCents: Long, due: LocalDate) =
        ScheduledPayment(id, "Pago $id", amountCents, category, due, Recurrence.MONTHLY, due.dayOfMonth)

    @Test
    fun `avisa pagos vencidos, de hoy y de manana pero no los lejanos`() {
        val reminders = ReminderComposer.compose(
            payments = listOf(
                payment(1, 10_000_00, today.minusDays(2)),
                payment(2, 10_000_00, today),
                payment(3, 10_000_00, today.plusDays(1)),
                payment(4, 10_000_00, today.plusDays(5)),
            ),
            availableCents = 1_000_000_00,
            plan = null,
            today = today,
        )

        assertEquals(listOf(1001, 1002, 1003), reminders.map { it.id })
        assertTrue(reminders[0].title.contains("vencido"))
        assertTrue(reminders[1].title.startsWith("Hoy"))
        assertTrue(reminders[2].title.startsWith("Mañana"))
        assertTrue(reminders.all { it.text.contains("Te alcanza") })
    }

    @Test
    fun `indica cuanto falta si la plata no alcanza`() {
        val reminder = ReminderComposer.compose(
            payments = listOf(payment(1, 500_000_00, today)),
            availableCents = 200_000_00,
            plan = null,
            today = today,
        ).single()

        assertTrue(reminder.text.contains("Te faltan"))
        assertEquals(ReminderKind.PAYMENT, reminder.kind)
    }

    @Test
    fun `solo avisa del plan cuando va rapido o se acabo`() {
        val plan = SpendingPlan(1, "Diciembre", 300_000_00, today.minusDays(9), today.plusDays(20))
        val onTrack = PlanCalculator.progress(plan, spentCents = 50_000_00, spentTodayCents = 0, today = today)
        val over = PlanCalculator.progress(plan, spentCents = 310_000_00, spentTodayCents = 0, today = today)

        assertTrue(ReminderComposer.compose(emptyList(), 0, onTrack, today).isEmpty())
        val reminder = ReminderComposer.compose(emptyList(), 0, over, today).single()
        assertEquals(ReminderKind.PLAN, reminder.kind)
        assertEquals(ReminderComposer.PLAN_REMINDER_ID, reminder.id)
    }
}
