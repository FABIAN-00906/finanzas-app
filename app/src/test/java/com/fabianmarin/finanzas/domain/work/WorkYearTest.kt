package com.fabianmarin.finanzas.domain.work

import java.time.LocalDate
import java.time.Month
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkYearTest {

    // Lleva la cuenta desde el lunes 2 de noviembre de 2026.
    private val settings = WorkSettings(80_000_00, startDate = LocalDate.of(2026, 11, 2))
    private val today = LocalDate.of(2026, 12, 18)

    @Test
    fun `resumen del ano con lo ganado, lo que falta y lo pagado`() {
        val marks = mapOf(LocalDate.of(2026, 11, 7) to DayMark(true, 120_000_00, "Horas extra"))
        val payments = listOf(
            WorkPayment(LocalDate.of(2026, 12, 7), 1, 320_000_00, LocalDate.of(2026, 12, 12)),
            WorkPayment(LocalDate.of(2026, 11, 30), 2, 400_000_00, LocalDate.of(2026, 12, 5)),
        )
        val summary = WorkYear.summary(2026, settings, marks, payments, today)

        val december = summary.months[11]
        // Diciembre de 2026: 21 días hábiles sin festivos; hasta el 18 van 13.
        assertEquals(13, december.workedDays)
        assertEquals(13 * 80_000_00L, december.earnedCents)
        assertEquals(8 * 80_000_00L, december.projectedCents)
        assertEquals(720_000_00L, december.paidCents)
        // Noviembre: 19 días hábiles (2 festivos) más el sábado 7 con horas extra.
        val november = summary.months[10]
        assertEquals(20, november.workedDays)
        assertEquals(19 * 80_000_00L + 120_000_00L, november.earnedCents)
        assertEquals(0L, november.projectedCents)
        assertEquals(Month.NOVEMBER, summary.bestMonth?.month?.month)
        assertEquals(summary.months.sumOf { it.earnedCents }, summary.earnedCents)
    }

    @Test
    fun `antes de empezar la cuenta solo cuentan los dias marcados`() {
        val marks = mapOf(LocalDate.of(2026, 3, 10) to DayMark(true))
        val summary = WorkYear.summary(2026, settings, marks, emptyList(), today)

        assertEquals(1, summary.months[2].workedDays)
        assertEquals(0, summary.months[9].workedDays)
        assertEquals(0L, summary.months[9].projectedCents)
        assertEquals(Month.NOVEMBER, summary.bestMonth?.month?.month)
    }

    @Test
    fun `un ano futuro es todo proyeccion y no tiene mejor mes`() {
        val summary = WorkYear.summary(2027, settings, emptyMap(), emptyList(), today)
        assertEquals(0L, summary.earnedCents)
        assertNull(summary.bestMonth)
        assertEquals(0L, summary.monthlyAverageCents)
        assertEquals(true, summary.projectedCents > 0)
    }
}
