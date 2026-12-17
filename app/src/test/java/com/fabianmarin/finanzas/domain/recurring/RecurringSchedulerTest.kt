package com.fabianmarin.finanzas.domain.recurring

import com.fabianmarin.finanzas.domain.payments.Recurrence
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecurringSchedulerTest {

    private val today = LocalDate.of(2026, 12, 17)

    @Test
    fun `si la fecha no ha llegado no se registra nada`() {
        val result = RecurringScheduler.catchUp(today.plusDays(3), Recurrence.MONTHLY, 20, today)
        assertTrue(result.dueDates.isEmpty())
        assertEquals(today.plusDays(3), result.nextDate)
    }

    @Test
    fun `el dia que llega se registra y pasa al mes siguiente`() {
        val result = RecurringScheduler.catchUp(today, Recurrence.MONTHLY, 17, today)
        assertEquals(listOf(today), result.dueDates)
        assertEquals(LocalDate.of(2027, 1, 17), result.nextDate)
    }

    @Test
    fun `se pone al dia con los periodos que faltaron`() {
        val result = RecurringScheduler.catchUp(LocalDate.of(2026, 10, 31), Recurrence.MONTHLY, 31, today)
        assertEquals(
            listOf(LocalDate.of(2026, 10, 31), LocalDate.of(2026, 11, 30)),
            result.dueDates,
        )
        assertEquals(LocalDate.of(2026, 12, 31), result.nextDate)
    }

    @Test
    fun `los semanales tambien se ponen al dia`() {
        val result = RecurringScheduler.catchUp(today.minusDays(14), Recurrence.WEEKLY, 3, today)
        assertEquals(3, result.dueDates.size)
        assertEquals(today.plusDays(7), result.nextDate)
    }

    @Test
    fun `hay un tope para no registrar demasiados`() {
        val result = RecurringScheduler.catchUp(today.minusYears(2), Recurrence.WEEKLY, 1, today)
        assertEquals(RecurringScheduler.MAX_CATCH_UP, result.dueDates.size)
        assertTrue(result.nextDate.isAfter(today))
    }
}
