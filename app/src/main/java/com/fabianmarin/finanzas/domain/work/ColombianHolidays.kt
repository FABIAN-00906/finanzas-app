package com.fabianmarin.finanzas.domain.work

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.ConcurrentHashMap

/** Día festivo con su nombre, tal como sale en el calendario colombiano. */
data class Holiday(val date: LocalDate, val name: String)

/**
 * Festivos de Colombia calculados para cualquier año (Ley 51 de 1983, "Ley Emiliani").
 *
 * - Fijos: caen siempre en su fecha.
 * - Trasladables: si no caen en lunes se pasan al lunes siguiente.
 * - Religiosos móviles: dependen de la Pascua; los que caen en jueves o viernes
 *   (Ascensión, Corpus Christi, Sagrado Corazón) se celebran el lunes siguiente.
 */
object ColombianHolidays {

    private val fixed = listOf(
        MonthDay.of(1, 1) to "Año Nuevo",
        MonthDay.of(5, 1) to "Día del Trabajo",
        MonthDay.of(7, 20) to "Día de la Independencia",
        MonthDay.of(8, 7) to "Batalla de Boyacá",
        MonthDay.of(12, 8) to "Inmaculada Concepción",
        MonthDay.of(12, 25) to "Navidad",
    )

    private val movedToMonday = listOf(
        MonthDay.of(1, 6) to "Reyes Magos",
        MonthDay.of(3, 19) to "San José",
        MonthDay.of(6, 29) to "San Pedro y San Pablo",
        MonthDay.of(8, 15) to "Asunción de la Virgen",
        MonthDay.of(10, 12) to "Día de la Raza",
        MonthDay.of(11, 1) to "Todos los Santos",
        MonthDay.of(11, 11) to "Independencia de Cartagena",
    )

    /** Días después del Domingo de Pascua; los positivos ya están corridos al lunes. */
    private val easterBased = listOf(
        -3L to "Jueves Santo",
        -2L to "Viernes Santo",
        43L to "Ascensión del Señor",
        64L to "Corpus Christi",
        71L to "Sagrado Corazón",
    )

    private val cache = ConcurrentHashMap<Int, Map<LocalDate, Holiday>>()

    /** Festivos del año ordenados por fecha. */
    fun forYear(year: Int): List<Holiday> = byDate(year).values.sortedBy { it.date }

    /** El festivo que cae en [date], o null si es un día normal. */
    fun holidayOn(date: LocalDate): Holiday? = byDate(date.year)[date]

    fun isHoliday(date: LocalDate): Boolean = holidayOn(date) != null

    /** Festivos entre [from] y [to], ambos incluidos. */
    fun between(from: LocalDate, to: LocalDate): List<Holiday> = (from.year..to.year)
        .flatMap(::forYear)
        .filter { !it.date.isBefore(from) && !it.date.isAfter(to) }

    /** Domingo de Pascua (algoritmo gregoriano anónimo de Meeus/Jones/Butcher). */
    fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = (h + l - 7 * m + 114) % 31 + 1
        return LocalDate.of(year, month, day)
    }

    private fun byDate(year: Int): Map<LocalDate, Holiday> = cache.getOrPut(year) { compute(year) }

    private fun compute(year: Int): Map<LocalDate, Holiday> {
        val easter = easterSunday(year)
        val holidays = fixed.map { (day, name) -> Holiday(day.atYear(year), name) } +
            movedToMonday.map { (day, name) -> Holiday(day.atYear(year).nextMondayOrSame(), name) } +
            easterBased.map { (offset, name) -> Holiday(easter.plusDays(offset), name) }
        // Si dos festivos caen el mismo lunes se cuenta una sola vez (se deja el primero).
        return holidays.distinctBy(Holiday::date).associateBy(Holiday::date)
    }

    private fun LocalDate.nextMondayOrSame(): LocalDate = with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY))
}
