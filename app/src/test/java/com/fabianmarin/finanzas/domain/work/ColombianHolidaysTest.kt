package com.fabianmarin.finanzas.domain.work

import java.time.DayOfWeek
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ColombianHolidaysTest {

    @Test
    fun `la pascua se calcula bien para varios anos`() {
        assertEquals(LocalDate.of(2024, 3, 31), ColombianHolidays.easterSunday(2024))
        assertEquals(LocalDate.of(2025, 4, 20), ColombianHolidays.easterSunday(2025))
        assertEquals(LocalDate.of(2026, 4, 5), ColombianHolidays.easterSunday(2026))
        assertEquals(LocalDate.of(2027, 3, 28), ColombianHolidays.easterSunday(2027))
        assertEquals(LocalDate.of(2038, 4, 25), ColombianHolidays.easterSunday(2038))
    }

    @Test
    fun `los 18 festivos de 2026 coinciden con el calendario oficial`() {
        val expected = listOf(
            "2026-01-01", "2026-01-12", "2026-03-23", "2026-04-02", "2026-04-03", "2026-05-01",
            "2026-05-18", "2026-06-08", "2026-06-15", "2026-06-29", "2026-07-20", "2026-08-07",
            "2026-08-17", "2026-10-12", "2026-11-02", "2026-11-16", "2026-12-08", "2026-12-25",
        ).map(LocalDate::parse)

        assertEquals(expected, ColombianHolidays.forYear(2026).map { it.date })
    }

    @Test
    fun `los festivos de 2027 coinciden con el calendario oficial`() {
        val expected = listOf(
            "2027-01-01", "2027-01-11", "2027-03-22", "2027-03-25", "2027-03-26", "2027-05-01",
            "2027-05-10", "2027-05-31", "2027-06-07", "2027-07-05", "2027-07-20", "2027-08-07",
            "2027-08-16", "2027-10-18", "2027-11-01", "2027-11-15", "2027-12-08", "2027-12-25",
        ).map(LocalDate::parse)

        assertEquals(expected, ColombianHolidays.forYear(2027).map { it.date })
    }

    @Test
    fun `los festivos trasladables siempre caen lunes`() {
        val movable = setOf("Reyes Magos", "San José", "Ascensión del Señor", "Corpus Christi", "Día de la Raza")
        (2020..2040).flatMap(ColombianHolidays::forYear)
            .filter { it.name in movable }
            .forEach { assertEquals(it.toString(), DayOfWeek.MONDAY, it.date.dayOfWeek) }
    }

    @Test
    fun `un trasladable que ya cae lunes no se mueve`() {
        // El 12 de octubre de 2026 es lunes.
        assertEquals("Día de la Raza", ColombianHolidays.holidayOn(LocalDate.of(2026, 10, 12))?.name)
    }

    @Test
    fun `consulta por fecha y por rango`() {
        assertTrue(ColombianHolidays.isHoliday(LocalDate.of(2026, 12, 8)))
        assertFalse(ColombianHolidays.isHoliday(LocalDate.of(2026, 12, 9)))
        assertNull(ColombianHolidays.holidayOn(LocalDate.of(2026, 1, 6)))

        val crossingYear = ColombianHolidays.between(LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 15))
        assertEquals(listOf("Navidad", "Año Nuevo", "Reyes Magos"), crossingYear.map { it.name })
    }
}
