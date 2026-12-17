package com.fabianmarin.finanzas.domain.payments

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentScheduleCalculatorTest {

    private val category = Category(1, "Vivienda", "home", 0xFF6366F1, TransactionType.EXPENSE)
    private val today = LocalDate.of(2026, 12, 17)

    private fun payment(
        id: Long,
        amountCents: Long,
        due: LocalDate,
        recurrence: Recurrence = Recurrence.NONE,
        anchorDay: Int = due.dayOfMonth,
    ) = ScheduledPayment(id, "Pago $id", amountCents, category, due, recurrence, anchorDay)

    @Test
    fun `pago mensual del 31 vuelve al 31 despues de un mes corto`() {
        val january = payment(1, 100, LocalDate.of(2027, 1, 31), Recurrence.MONTHLY)
        val february = january.copy(dueDate = january.nextDueDate()!!)
        assertEquals(LocalDate.of(2027, 2, 28), february.dueDate)
        assertEquals(LocalDate.of(2027, 3, 31), february.nextDueDate())
    }

    @Test
    fun `pago semanal avanza siete dias y el de una vez no se repite`() {
        assertEquals(today.plusWeeks(1), payment(1, 100, today, Recurrence.WEEKLY).nextDueDate())
        assertNull(payment(2, 100, today).nextDueDate())
    }

    @Test
    fun `la plata disponible cubre los pagos en orden de fecha`() {
        val summary = PaymentScheduleCalculator.compute(
            payments = listOf(
                payment(1, 300_000_00, today.plusDays(10)),
                payment(2, 500_000_00, today.plusDays(2)),
            ),
            availableCents = 600_000_00,
            today = today,
        )

        assertEquals(listOf(2L, 1L), summary.occurrences.map { it.payment.id })
        assertTrue(summary.occurrences[0].isCovered)
        assertEquals(200_000_00L, summary.occurrences[1].shortfallCents)
        assertEquals(800_000_00L, summary.totalDueCents)
        assertEquals(200_000_00L, summary.shortfallCents)
        assertEquals(0L, summary.leftoverCents)
    }

    @Test
    fun `cuando alcanza no falta nada y se calcula lo que sobra`() {
        val summary = PaymentScheduleCalculator.compute(
            payments = listOf(payment(1, 100_000_00, today.plusDays(3))),
            availableCents = 250_000_00,
            today = today,
        )

        assertEquals(0L, summary.shortfallCents)
        assertEquals(150_000_00L, summary.leftoverCents)
        assertEquals(DueStatus.THIS_WEEK, summary.nextOccurrence?.status)
    }

    @Test
    fun `saldo negativo deja todos los pagos sin cubrir`() {
        val summary = PaymentScheduleCalculator.compute(
            payments = listOf(payment(1, 50_000_00, today)),
            availableCents = -10_000_00,
            today = today,
        )

        assertEquals(50_000_00L, summary.shortfallCents)
        assertEquals(DueStatus.TODAY, summary.occurrences.single().status)
    }

    @Test
    fun `un pago semanal aparece varias veces en el horizonte y solo la primera se puede pagar`() {
        val summary = PaymentScheduleCalculator.compute(
            payments = listOf(payment(1, 20_000_00, today.minusDays(1), Recurrence.WEEKLY)),
            availableCents = 1_000_000_00,
            today = today,
        )

        // Ayer (vencido) + 4 semanas siguientes dentro de los 30 días.
        assertEquals(5, summary.occurrences.size)
        assertEquals(DueStatus.OVERDUE, summary.occurrences.first().status)
        assertTrue(summary.occurrences.first().isNext)
        assertFalse(summary.occurrences.drop(1).any { it.isNext })
    }

    @Test
    fun `un pago lejano se muestra una vez pero sus repeticiones no se proyectan`() {
        val summary = PaymentScheduleCalculator.compute(
            payments = listOf(payment(1, 100_000_00, today.plusDays(45), Recurrence.WEEKLY)),
            availableCents = 0,
            today = today,
        )

        assertEquals(1, summary.occurrences.size)
        assertEquals(DueStatus.LATER, summary.occurrences.single().status)
        assertEquals(100_000_00L, summary.shortfallCents)
    }
}
