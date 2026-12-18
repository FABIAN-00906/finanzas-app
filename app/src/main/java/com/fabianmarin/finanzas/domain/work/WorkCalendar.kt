package com.fabianmarin.finanzas.domain.work

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Cómo le pagan a uno: una tarifa por día y los días que se trabajan normalmente. */
data class WorkSettings(val dailyRateCents: Long = 0, val usualDays: Set<DayOfWeek> = DEFAULT_DAYS) {
    val isConfigured: Boolean get() = dailyRateCents > 0 && usualDays.isNotEmpty()

    companion object {
        /** De lunes a viernes; el sábado se marca a mano cuando se trabaja. */
        val DEFAULT_DAYS: Set<DayOfWeek> = DayOfWeek.entries.take(5).toSet()
    }
}

/** En qué quedó un día del calendario de trabajo. */
enum class WorkDayStatus {
    /** Ya pasó (o es hoy) y se trabajó: la plata ya se ganó. */
    WORKED,

    /** Todavía no llega y se va a trabajar: la plata está proyectada. */
    PLANNED,

    /** Era día de trabajo pero se marcó que no se trabajó. */
    MISSED,

    /** Festivo: no se trabaja salvo que se marque. */
    HOLIDAY,

    /** Día libre normal (sábado o domingo si no se trabajan). */
    OFF,
    ;

    val counts: Boolean get() = this == WORKED || this == PLANNED
}

data class WorkDay(
    val date: LocalDate,
    val status: WorkDayStatus,
    val holiday: Holiday?,
    /** true si es uno de los días que normalmente se trabajan. */
    val isUsualDay: Boolean,
    /** Lo que el usuario marcó para este día, o null si no ha dicho nada. */
    val mark: Boolean?,
    /** true si lo marcado cambia lo que la app suponía para este día. */
    val isMarked: Boolean,
    val amountCents: Long,
) {
    /** Sábado (u otro día libre que no es festivo) sobre el que todavía no se ha dicho nada. */
    val isUnansweredOptional: Boolean get() = status == WorkDayStatus.OFF && mark == null
}

/** Lo que se gana en un rango de días (una semana o un mes). */
data class WorkPeriod(val start: LocalDate, val end: LocalDate, val days: List<WorkDay>) {
    val earnedCents: Long get() = days.filter { it.status == WorkDayStatus.WORKED }.sumOf { it.amountCents }
    val projectedCents: Long get() = days.filter { it.status == WorkDayStatus.PLANNED }.sumOf { it.amountCents }

    /** Lo que se habrá ganado al final del periodo si se cumple lo planeado. */
    val totalCents: Long get() = earnedCents + projectedCents
    val workedDays: Int get() = days.count { it.status == WorkDayStatus.WORKED }
    val plannedDays: Int get() = days.count { it.status == WorkDayStatus.PLANNED }
    val totalDays: Int get() = workedDays + plannedDays
    val holidays: List<Holiday> get() = days.mapNotNull { it.holiday }

    /** Los días de este periodo que caen entre [from] y [to]. */
    fun slice(from: LocalDate, to: LocalDate): WorkPeriod {
        val start = maxOf(from, start)
        val end = minOf(to, end)
        return WorkPeriod(start, end, days.filter { !it.date.isBefore(start) && !it.date.isAfter(end) })
    }
}

/**
 * Calcula qué días se trabajan y cuánto se gana.
 *
 * Reglas, en orden:
 * 1. Si el usuario marcó el día (trabajé / no trabajé) manda lo que marcó.
 * 2. Los festivos de Colombia no se cuentan.
 * 3. Los días normales de trabajo se cuentan.
 * 4. Los demás (por ejemplo el sábado) no se cuentan hasta que se marquen.
 *
 * Los días hasta hoy (incluido) son plata ganada; los siguientes son proyección.
 */
object WorkCalendar {

    /** Lo que la app supone para [date] si el usuario no dice nada. */
    fun worksByDefault(date: LocalDate, settings: WorkSettings): Boolean =
        date.dayOfWeek in settings.usualDays && !ColombianHolidays.isHoliday(date)

    fun day(date: LocalDate, settings: WorkSettings, marks: Map<LocalDate, Boolean>, today: LocalDate): WorkDay {
        val holiday = ColombianHolidays.holidayOn(date)
        val isUsual = date.dayOfWeek in settings.usualDays
        val mark = marks[date]
        val works = mark ?: worksByDefault(date, settings)
        val status = when {
            works && date.isAfter(today) -> WorkDayStatus.PLANNED
            works -> WorkDayStatus.WORKED
            holiday != null -> WorkDayStatus.HOLIDAY
            isUsual -> WorkDayStatus.MISSED
            else -> WorkDayStatus.OFF
        }
        return WorkDay(
            date = date,
            status = status,
            holiday = holiday,
            isUsualDay = isUsual,
            mark = mark,
            isMarked = mark != null && mark != worksByDefault(date, settings),
            amountCents = if (works) settings.dailyRateCents else 0,
        )
    }

    fun period(start: LocalDate, end: LocalDate, settings: WorkSettings, marks: Map<LocalDate, Boolean>, today: LocalDate): WorkPeriod {
        val days = generateSequence(start) { it.plusDays(1) }
            .takeWhile { !it.isAfter(end) }
            .map { day(it, settings, marks, today) }
            .toList()
        return WorkPeriod(start, end, days)
    }

    fun week(weekStart: LocalDate, settings: WorkSettings, marks: Map<LocalDate, Boolean>, today: LocalDate) =
        period(weekStart, weekStart.plusDays(6), settings, marks, today)

    fun month(month: YearMonth, settings: WorkSettings, marks: Map<LocalDate, Boolean>, today: LocalDate) =
        period(month.atDay(1), month.atEndOfMonth(), settings, marks, today)

    /** Valor que hay que guardar al tocar un día: lo contrario de lo que muestra ahora. */
    fun toggledMark(day: WorkDay): Boolean = !day.status.counts

    /** Lunes de la semana de [date]. */
    fun weekStartOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Mes al que pertenece la semana: el del jueves, como en el calendario ISO. */
    fun monthOfWeek(weekStart: LocalDate): YearMonth = YearMonth.from(weekStart.plusDays(3))

    /** Lunes de cada semana que toca el mes, aunque empiece en el mes anterior. */
    fun weekStartsIn(month: YearMonth): List<LocalDate> = generateSequence(weekStartOf(month.atDay(1))) { it.plusWeeks(1) }
        .takeWhile { !it.isAfter(month.atEndOfMonth()) }
        .toList()
}

/** Configuración completa: cómo se gana y dónde se registra el pago. */
data class WorkProfile(val settings: WorkSettings, val categoryId: Long? = null, val accountId: Long? = null)

/** Pago recibido por una semana de trabajo. */
data class WorkPayment(val weekStart: LocalDate, val transactionId: Long, val amountCents: Long, val paidOn: LocalDate)
