package com.fabianmarin.finanzas.domain.work

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkCalendarTest {

    private val settings = WorkSettings(dailyRateCents = 80_000_00)

    // Semana del lunes 7 al domingo 13 de diciembre de 2026; el martes 8 es festivo.
    private val holidayWeek = LocalDate.of(2026, 12, 7)

    // Semana normal: lunes 14 al domingo 20 de diciembre de 2026.
    private val normalWeek = LocalDate.of(2026, 12, 14)

    @Test
    fun `semana completa de lunes a viernes da cinco dias`() {
        val week = WorkCalendar.week(normalWeek, settings, emptyMap(), today = LocalDate.of(2026, 12, 20))

        assertEquals(5, week.workedDays)
        assertEquals(400_000_00L, week.earnedCents)
        assertEquals(0L, week.projectedCents)
        assertEquals(WorkDayStatus.OFF, week.days[5].status)
        assertEquals(WorkDayStatus.OFF, week.days[6].status)
    }

    @Test
    fun `el festivo no se cuenta`() {
        val week = WorkCalendar.week(holidayWeek, settings, emptyMap(), today = LocalDate.of(2026, 12, 13))

        assertEquals(4, week.workedDays)
        assertEquals(320_000_00L, week.totalCents)
        assertEquals(WorkDayStatus.HOLIDAY, week.days[1].status)
        assertEquals("Inmaculada Concepción", week.holidays.single().name)
    }

    @Test
    fun `lo que no ha llegado es proyeccion y hoy ya cuenta como ganado`() {
        // Hoy es miércoles 16.
        val week = WorkCalendar.week(normalWeek, settings, emptyMap(), today = LocalDate.of(2026, 12, 16))

        assertEquals(3, week.workedDays)
        assertEquals(2, week.plannedDays)
        assertEquals(240_000_00L, week.earnedCents)
        assertEquals(160_000_00L, week.projectedCents)
        assertEquals(400_000_00L, week.totalCents)
    }

    @Test
    fun `marcar el sabado suma ese dia`() {
        val saturday = normalWeek.plusDays(5)
        val week = WorkCalendar.week(normalWeek, settings, mapOf(saturday to DayMark(true)), today = saturday)

        assertEquals(6, week.workedDays)
        assertEquals(480_000_00L, week.earnedCents)
        assertTrue(week.days[5].isMarked)
    }

    @Test
    fun `marcar que no se trabajo un dia normal lo descuenta`() {
        val wednesday = normalWeek.plusDays(2)
        val week = WorkCalendar.week(normalWeek, settings, mapOf(wednesday to DayMark(false)), today = LocalDate.of(2026, 12, 20))

        assertEquals(WorkDayStatus.MISSED, week.days[2].status)
        assertEquals(320_000_00L, week.earnedCents)
    }

    @Test
    fun `trabajar un festivo se puede marcar`() {
        val holiday = holidayWeek.plusDays(1)
        val week = WorkCalendar.week(holidayWeek, settings, mapOf(holiday to DayMark(true)), today = LocalDate.of(2026, 12, 13))

        assertEquals(WorkDayStatus.WORKED, week.days[1].status)
        assertEquals("Inmaculada Concepción", week.days[1].holiday?.name)
        assertEquals(400_000_00L, week.earnedCents)
    }

    @Test
    fun `al tocar un dia se guarda lo contrario de lo que muestra`() {
        val today = LocalDate.of(2026, 12, 20)
        val saturday = WorkCalendar.day(normalWeek.plusDays(5), settings, emptyMap(), today)
        assertTrue(saturday.isUnansweredOptional)
        assertEquals(DayMark(true), WorkCalendar.toggledMark(saturday))

        val markedSaturday = WorkCalendar.day(saturday.date, settings, mapOf(saturday.date to DayMark(true)), today)
        assertEquals(DayMark(false), WorkCalendar.toggledMark(markedSaturday))

        // Decir que no se trabajó el sábado lo deja libre pero ya respondido.
        val answeredNo = WorkCalendar.day(saturday.date, settings, mapOf(saturday.date to DayMark(false)), today)
        assertEquals(WorkDayStatus.OFF, answeredNo.status)
        assertFalse(answeredNo.isUnansweredOptional)

        val monday = WorkCalendar.day(normalWeek, settings, emptyMap(), today)
        assertEquals(DayMark(false), WorkCalendar.toggledMark(monday))

        val holiday = WorkCalendar.day(holidayWeek.plusDays(1), settings, emptyMap(), today)
        assertFalse(holiday.isUnansweredOptional)
        assertEquals(DayMark(true), WorkCalendar.toggledMark(holiday))
    }

    @Test
    fun `una marca igual a lo supuesto no se muestra como cambio`() {
        val day = WorkCalendar.day(normalWeek, settings, mapOf(normalWeek to DayMark(true)), LocalDate.of(2026, 12, 20))
        assertFalse(day.isMarked)
    }

    @Test
    fun `diciembre de 2026 tiene 21 dias habiles sin festivos`() {
        // 23 días de lunes a viernes menos el 8 y el 25 de diciembre.
        val month = WorkCalendar.month(YearMonth.of(2026, 12), settings, emptyMap(), today = LocalDate.of(2026, 12, 17))

        assertEquals(21, month.totalDays)
        assertEquals(12, month.workedDays)
        assertEquals(9, month.plannedDays)
        assertEquals(1_680_000_00L, month.totalCents)
        assertEquals(listOf(8, 25), month.holidays.map { it.date.dayOfMonth })
    }

    @Test
    fun `dias de trabajo personalizados`() {
        val sixDays = WorkSettings(50_000_00, DayOfWeek.entries.take(6).toSet())
        val week = WorkCalendar.week(normalWeek, sixDays, emptyMap(), today = LocalDate.of(2026, 12, 20))
        assertEquals(6, week.workedDays)
        assertEquals(300_000_00L, week.earnedCents)
    }

    @Test
    fun `sin tarifa no esta configurado y no suma`() {
        assertFalse(WorkSettings().isConfigured)
        assertTrue(settings.isConfigured)
        val week = WorkCalendar.week(normalWeek, WorkSettings(), emptyMap(), today = LocalDate.of(2026, 12, 20))
        assertEquals(0L, week.totalCents)
    }

    @Test
    fun `el inicio de semana es el lunes`() {
        assertEquals(normalWeek, WorkCalendar.weekStartOf(LocalDate.of(2026, 12, 20)))
        assertEquals(normalWeek, WorkCalendar.weekStartOf(normalWeek))
        assertEquals(normalWeek, WorkCalendar.weekStartOf(LocalDate.of(2026, 12, 17)))
    }

    @Test
    fun `semanas del mes y mes de cada semana`() {
        val weeks = WorkCalendar.weekStartsIn(YearMonth.of(2026, 12))
        assertEquals(listOf(30, 7, 14, 21, 28), weeks.map { it.dayOfMonth })
        // La semana del 30 de noviembre tiene su jueves en diciembre.
        assertEquals(YearMonth.of(2026, 12), WorkCalendar.monthOfWeek(weeks.first()))
        assertEquals(YearMonth.of(2026, 7), WorkCalendar.monthOfWeek(LocalDate.of(2026, 6, 29)))
    }

    @Test
    fun `un corte del mes solo tiene los dias de esa semana dentro del mes`() {
        val month = WorkCalendar.month(YearMonth.of(2026, 12), settings, emptyMap(), today = LocalDate.of(2026, 12, 31))
        val firstWeek = month.slice(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 6))

        assertEquals(LocalDate.of(2026, 12, 1), firstWeek.start)
        assertEquals(4, firstWeek.workedDays)
        assertEquals(
            month.totalCents,
            WorkCalendar.weekStartsIn(YearMonth.of(2026, 12)).sumOf {
                month.slice(it, it.plusDays(6)).totalCents
            },
        )
    }

    @Test
    fun `lo que queda es lo ganado menos los gastos`() {
        val week = WorkCalendar.week(normalWeek, settings, emptyMap(), today = normalWeek)
        val outlook = WorkOutlook(week, PeriodExpenses(spentCents = 150_000_00, upcoming = emptyList()))
        assertEquals(250_000_00L, outlook.leftoverCents)
    }

    @Test
    fun `un dia con valor distinto suma ese valor`() {
        val today = LocalDate.of(2026, 12, 20)
        val half = DayPreset.HALF.amountFor(settings.dailyRateCents)
        val marks = mapOf(
            normalWeek to DayMark(true, half, "Medio día"),
            normalWeek.plusDays(5) to DayMark(true, DayPreset.ONE_AND_HALF.amountFor(settings.dailyRateCents), "Horas extra"),
        )
        val week = WorkCalendar.week(normalWeek, settings, marks, today)

        assertEquals(40_000_00L, week.days[0].amountCents)
        assertTrue(week.days[0].hasCustomAmount)
        assertTrue(week.days[0].isMarked)
        assertEquals(120_000_00L, week.days[5].amountCents)
        assertEquals(40_000_00L + 4 * 80_000_00L + 120_000_00L, week.totalCents)
        assertEquals(6, week.workedDays)
    }

    @Test
    fun `un dia marcado como no trabajado no suma aunque tenga valor`() {
        val week = WorkCalendar.week(normalWeek, settings, mapOf(normalWeek to DayMark(false)), LocalDate.of(2026, 12, 20))
        assertEquals(0L, week.days[0].amountCents)
        assertFalse(week.days[0].hasCustomAmount)
    }

    @Test
    fun `valores rapidos del dia`() {
        assertEquals(40_000_00L, DayPreset.HALF.amountFor(80_000_00))
        assertEquals(80_000_00L, DayPreset.FULL.amountFor(80_000_00))
        assertEquals(120_000_00L, DayPreset.ONE_AND_HALF.amountFor(80_000_00))
        assertEquals(160_000_00L, DayPreset.DOUBLE.amountFor(80_000_00))
    }

    @Test
    fun `la semana que se paga depende del dia de pago`() {
        // Sábado 19 y viernes 18: se paga la misma semana.
        assertEquals(normalWeek, WorkCalendar.weekPaidOn(LocalDate.of(2026, 12, 19)))
        assertEquals(normalWeek, WorkCalendar.weekPaidOn(LocalDate.of(2026, 12, 18)))
        // Lunes 21: se paga la semana anterior.
        assertEquals(normalWeek, WorkCalendar.weekPaidOn(LocalDate.of(2026, 12, 21)))
        assertEquals(holidayWeek, WorkCalendar.weekPaidOn(LocalDate.of(2026, 12, 17)))
    }

    @Test
    fun `lo que se aparta del pago se redondea y necesita una meta`() {
        assertEquals(0L, WorkProfile(settings, savingsPercent = 10).savingsFor(400_000_00))
        assertEquals(40_000_00L, WorkProfile(settings, savingsGoalId = 1, savingsPercent = 10).savingsFor(400_000_00))
        // 15% de $ 333.333 = $ 49.999,95 -> $ 50.000
        assertEquals(50_000_00L, WorkProfile(settings, savingsGoalId = 1, savingsPercent = 15).savingsFor(333_333_00))
    }

    @Test
    fun `el pago del sabado cubre hasta el viernes siguiente`() {
        // Semana del 14 al 20 de diciembre, pagan los sábados: el lunes 21 sale de este pago.
        val cycle = WorkCalendar.payCycle(normalWeek, DayOfWeek.SATURDAY)
        assertEquals(PayCycle(LocalDate.of(2026, 12, 19), LocalDate.of(2026, 12, 25)), cycle)
    }

    @Test
    fun `si el pago llega tarde el ciclo empieza ese dia y termina igual`() {
        val cycle = WorkCalendar.payCycle(normalWeek, DayOfWeek.SATURDAY, paidOn = LocalDate.of(2026, 12, 21))
        assertEquals(PayCycle(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 25)), cycle)
    }

    @Test
    fun `si pagan entre semana el pago llega la semana siguiente`() {
        // Pagan los lunes: la semana del 14 se paga el lunes 21 y cubre hasta el domingo 27.
        val cycle = WorkCalendar.payCycle(normalWeek, DayOfWeek.MONDAY)
        assertEquals(PayCycle(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 27)), cycle)
    }

    @Test
    fun `sin dia fijo de pago el ciclo es la semana o siete dias desde el pago`() {
        assertEquals(PayCycle(normalWeek, normalWeek.plusDays(6)), WorkCalendar.payCycle(normalWeek, payDay = null))
        val paid = LocalDate.of(2026, 12, 18)
        assertEquals(PayCycle(paid, paid.plusDays(6)), WorkCalendar.payCycle(normalWeek, payDay = null, paidOn = paid))
    }

    @Test
    fun `la semana en curso arranca el ultimo dia de pago`() {
        val saturday = LocalDate.of(2026, 12, 19)
        // Sábado de pago: arranca hoy. Martes: arrancó el sábado anterior.
        assertEquals(PayCycle(saturday, saturday.plusDays(6)), WorkCalendar.currentPayCycle(saturday, DayOfWeek.SATURDAY))
        assertEquals(PayCycle(saturday, saturday.plusDays(6)), WorkCalendar.currentPayCycle(saturday.plusDays(3), DayOfWeek.SATURDAY))
        // Sin día fijo de pago es la semana de lunes a domingo.
        assertEquals(PayCycle(normalWeek, normalWeek.plusDays(6)), WorkCalendar.currentPayCycle(saturday, null))
    }
}
