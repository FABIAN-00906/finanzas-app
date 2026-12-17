package com.fabianmarin.finanzas.util

import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthExtensionsTest {

    @Test
    fun `convierte mes a clave numerica y viceversa`() {
        val month = YearMonth.of(2026, 12)
        assertEquals(202612, month.toKey())
        assertEquals(month, yearMonthFromKey(202612))
    }

    @Test
    fun `rango de dias cubre todo el mes`() {
        val range = YearMonth.of(2026, 2).epochDayRange()
        assertEquals(LocalDate.of(2026, 2, 1).toEpochDay(), range.first)
        assertEquals(LocalDate.of(2026, 2, 28).toEpochDay(), range.last)
    }

    @Test
    fun `nombre del mes en espanol`() {
        assertEquals("Diciembre 2026", YearMonth.of(2026, 12).displayName())
    }

    @Test
    fun `nombres amigables de fecha`() {
        val today = LocalDate.of(2026, 12, 17)
        assertEquals("Hoy", today.friendlyName(today))
        assertEquals("Ayer", today.minusDays(1).friendlyName(today))
        assertEquals("Lunes, 14 de diciembre", LocalDate.of(2026, 12, 14).friendlyName(today))
    }
}
