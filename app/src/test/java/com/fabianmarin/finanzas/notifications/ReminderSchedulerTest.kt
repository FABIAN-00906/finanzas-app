package com.fabianmarin.finanzas.notifications

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderSchedulerTest {

    @Test
    fun `antes de las 8 se programa para hoy`() {
        val delay = ReminderScheduler.delayUntilNextRun(LocalDateTime.of(2026, 12, 17, 6, 30))
        assertEquals(Duration.ofMinutes(90), delay)
    }

    @Test
    fun `despues de las 8 se programa para manana`() {
        val delay = ReminderScheduler.delayUntilNextRun(LocalDateTime.of(2026, 12, 17, 13, 0))
        assertEquals(Duration.ofHours(19), delay)
    }

    @Test
    fun `los avisos de trabajo salen a las 6 de la tarde`() {
        val delay = ReminderScheduler.delayUntilNextRun(LocalDateTime.of(2026, 12, 19, 13, 0), ReminderScheduler.WORK_REMINDER_TIME)
        assertEquals(Duration.ofHours(5), delay)
    }

    @Test
    fun `la copia automatica se guarda a la 1 de la manana`() {
        val delay = ReminderScheduler.delayUntilNextRun(LocalDateTime.of(2026, 12, 19, 22, 0), ReminderScheduler.AUTO_BACKUP_TIME)
        assertEquals(Duration.ofHours(3), delay)
    }

    @Test
    fun `el resumen semanal sale el domingo a las 7 de la noche`() {
        // Viernes 18 de diciembre de 2026 a las 6 p. m.: faltan 2 días y 1 hora.
        val friday = ReminderScheduler.delayUntilNextWeekly(LocalDateTime.of(2026, 12, 18, 18, 0), DayOfWeek.SUNDAY, LocalTime.of(19, 0))
        assertEquals(Duration.ofHours(49), friday)
        // El domingo después de las 7 queda para el otro domingo.
        val sundayLate = ReminderScheduler.delayUntilNextWeekly(
            LocalDateTime.of(2026, 12, 20, 20, 0),
            DayOfWeek.SUNDAY,
            LocalTime.of(19, 0),
        )
        assertEquals(Duration.ofDays(7).minusHours(1), sundayLate)
    }
}
