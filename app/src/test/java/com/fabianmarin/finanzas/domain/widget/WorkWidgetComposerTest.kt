package com.fabianmarin.finanzas.domain.widget

import com.fabianmarin.finanzas.domain.work.DayMark
import com.fabianmarin.finanzas.domain.work.WorkCalendar
import com.fabianmarin.finanzas.domain.work.WorkSettings
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class WorkWidgetComposerTest {

    private val settings = WorkSettings(80_000_00)
    private val monday = LocalDate.of(2026, 12, 14)
    private val format: (Long) -> String = { "$" + it / 100 }

    private fun compose(today: LocalDate, marks: Map<LocalDate, DayMark> = emptyMap()) =
        WorkWidgetComposer.compose(WorkCalendar.week(monday, settings, marks, today), today, format)

    @Test
    fun `sin configurar invita a configurar`() {
        val summary = WorkWidgetComposer.compose(null, monday, format)
        assertFalse(summary.isConfigured)
        assertEquals(TodayAction.NONE, summary.todayAction)
    }

    @Test
    fun `entre semana muestra lo que lleva y ofrece marcar que no trabajo`() {
        val summary = compose(monday.plusDays(2))
        assertEquals("Esta semana te vas a hacer", summary.title)
        assertEquals(5 * 80_000_00L, summary.amountCents)
        assertEquals("Llevas $240000 · faltan $160000", summary.subtitle)
        assertEquals("Hoy suma $80000", summary.todayLine)
        assertEquals(TodayAction.OFFER_DAY_OFF, summary.todayAction)
    }

    @Test
    fun `el sabado pregunta si trabajo`() {
        val saturday = monday.plusDays(5)
        val summary = compose(saturday)
        assertEquals("Esta semana te hiciste", summary.title)
        assertEquals("¿Trabajaste hoy?", summary.todayLine)
        assertEquals(TodayAction.ASK, summary.todayAction)

        val answered = compose(saturday, mapOf(saturday to DayMark(true)))
        assertEquals(6 * 80_000_00L, answered.amountCents)
        assertEquals("Hoy trabajaste: $80000", answered.todayLine)
        assertEquals(TodayAction.NONE, answered.todayAction)
    }

    @Test
    fun `un festivo pregunta y uno marcado como libre no ofrece botones`() {
        val christmas = LocalDate.of(2026, 12, 25)
        val week = WorkCalendar.week(LocalDate.of(2026, 12, 21), settings, emptyMap(), christmas)
        val summary = WorkWidgetComposer.compose(week, christmas, format)
        assertEquals(TodayAction.ASK, summary.todayAction)
        assertEquals(true, summary.todayLine.startsWith("Hoy es festivo"))

        val tuesday = monday.plusDays(1)
        val missed = compose(tuesday, mapOf(tuesday to DayMark(false)))
        assertEquals("Hoy no trabajaste", missed.todayLine)
        assertEquals(TodayAction.NONE, missed.todayAction)
    }
}
