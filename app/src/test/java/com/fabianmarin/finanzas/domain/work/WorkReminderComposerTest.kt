package com.fabianmarin.finanzas.domain.work

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkReminderComposerTest {

    private val profile = WorkProfile(WorkSettings(80_000_00))
    private val weekStart = LocalDate.of(2026, 12, 14)
    private val saturday = LocalDate.of(2026, 12, 19)

    private fun compose(
        profile: WorkProfile? = this.profile,
        today: LocalDate = saturday,
        marks: Map<LocalDate, DayMark> = emptyMap(),
        paid: Boolean = false,
    ): List<WorkReminder> {
        val settings = profile?.settings ?: WorkSettings()
        val day = WorkCalendar.day(today, settings, marks, today)
        val week = WorkCalendar.week(WorkCalendar.weekPaidOn(today), settings, marks, today)
        return WorkReminderComposer.compose(profile, day, week, paid)
    }

    @Test
    fun `el sabado pregunta si trabajo y avisa el pago de la semana`() {
        val reminders = compose()

        val ask = reminders[0] as WorkReminder.AskDay
        assertEquals(saturday, ask.date)
        assertTrue(ask.text.contains("80.000"))
        val payday = reminders[1] as WorkReminder.Payday
        assertEquals(weekStart, payday.weekStart)
        assertEquals(400_000_00L, payday.amountCents)
    }

    @Test
    fun `si ya respondio el sabado no vuelve a preguntar`() {
        val reminders = compose(marks = mapOf(saturday to DayMark(false)))
        assertEquals(listOf(WorkReminder.Payday::class), reminders.map { it::class })
    }

    @Test
    fun `si la semana ya esta pagada no avisa el pago`() {
        assertEquals(listOf(WorkReminder.AskDay::class), compose(paid = true).map { it::class })
    }

    @Test
    fun `otro dia de pago y entre semana no hay avisos`() {
        assertEquals(emptyList<WorkReminder>(), compose(today = LocalDate.of(2026, 12, 16)))
        val mondayPay = profile.copy(payDay = java.time.DayOfWeek.MONDAY)
        val monday = compose(profile = mondayPay, today = LocalDate.of(2026, 12, 21)).single() as WorkReminder.Payday
        assertEquals(weekStart, monday.weekStart)
    }

    @Test
    fun `sin configurar o con avisos apagados no hay avisos`() {
        assertEquals(emptyList<WorkReminder>(), compose(profile = null))
        assertEquals(emptyList<WorkReminder>(), compose(profile = profile.copy(reminders = false)))
    }
}
