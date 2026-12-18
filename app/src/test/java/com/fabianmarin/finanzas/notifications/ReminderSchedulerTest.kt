package com.fabianmarin.finanzas.notifications

import java.time.Duration
import java.time.LocalDateTime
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
}
