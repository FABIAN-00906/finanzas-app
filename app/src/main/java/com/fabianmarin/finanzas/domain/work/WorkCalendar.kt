package com.fabianmarin.finanzas.domain.work

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/**
 * Cómo le pagan a uno: una tarifa por día y los días que se trabajan normalmente.
 * [startDate] es desde cuándo se lleva la cuenta: antes de esa fecha solo cuentan los días marcados.
 */
data class WorkSettings(val dailyRateCents: Long = 0, val usualDays: Set<DayOfWeek> = DEFAULT_DAYS, val startDate: LocalDate? = null) {
    val isConfigured: Boolean get() = dailyRateCents > 0 && usualDays.isNotEmpty()

    companion object {
        /** De lunes a viernes; el sábado se marca a mano cuando se trabaja. */
        val DEFAULT_DAYS: Set<DayOfWeek> = DayOfWeek.entries.take(5).toSet()
    }
}

/**
 * Lo que el usuario dijo de un día: si trabajó y, si le pagaron distinto
 * (medio día, horas extra, un bono), cuánto y por qué.
 */
data class DayMark(val worked: Boolean, val amountCents: Long? = null, val note: String? = null) {
    init {
        require(amountCents == null || amountCents > 0) { "El valor del día debe ser mayor que cero" }
    }
}

/** Valores rápidos para un día que no se paga igual que los demás. */
enum class DayPreset(val label: String, val numerator: Int, val denominator: Int) {
    HALF("Medio día", 1, 2),
    FULL("Día completo", 1, 1),
    ONE_AND_HALF("Día y medio", 3, 2),
    DOUBLE("Doble", 2, 1),
    ;

    fun amountFor(dailyRateCents: Long): Long = dailyRateCents * numerator / denominator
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
    val mark: DayMark?,
    /** true si lo marcado cambia lo que la app suponía para este día. */
    val isMarked: Boolean,
    val amountCents: Long,
) {
    /** true si este día se paga distinto a la tarifa normal. */
    val hasCustomAmount: Boolean get() = status.counts && mark?.amountCents != null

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
 * 2. Antes de la fecha en que se empezó a llevar la cuenta no se cuenta nada.
 * 3. Los festivos de Colombia no se cuentan.
 * 4. Los días normales de trabajo se cuentan.
 * 5. Los demás (por ejemplo el sábado) no se cuentan hasta que se marquen.
 *
 * Los días hasta hoy (incluido) son plata ganada; los siguientes son proyección.
 */
object WorkCalendar {

    /** Lo que la app supone para [date] si el usuario no dice nada. */
    fun worksByDefault(date: LocalDate, settings: WorkSettings): Boolean = date.dayOfWeek in settings.usualDays &&
        !ColombianHolidays.isHoliday(date) &&
        settings.startDate?.let { !date.isBefore(it) } != false

    fun day(date: LocalDate, settings: WorkSettings, marks: Map<LocalDate, DayMark>, today: LocalDate): WorkDay {
        val holiday = ColombianHolidays.holidayOn(date)
        val isUsual = date.dayOfWeek in settings.usualDays
        val mark = marks[date]
        val byDefault = worksByDefault(date, settings)
        val works = mark?.worked ?: byDefault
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
            isMarked = mark != null && (mark.worked != byDefault || mark.amountCents != null),
            amountCents = if (works) mark?.amountCents ?: settings.dailyRateCents else 0,
        )
    }

    fun period(start: LocalDate, end: LocalDate, settings: WorkSettings, marks: Map<LocalDate, DayMark>, today: LocalDate): WorkPeriod {
        val days = generateSequence(start) { it.plusDays(1) }
            .takeWhile { !it.isAfter(end) }
            .map { day(it, settings, marks, today) }
            .toList()
        return WorkPeriod(start, end, days)
    }

    fun week(weekStart: LocalDate, settings: WorkSettings, marks: Map<LocalDate, DayMark>, today: LocalDate) =
        period(weekStart, weekStart.plusDays(6), settings, marks, today)

    fun month(month: YearMonth, settings: WorkSettings, marks: Map<LocalDate, DayMark>, today: LocalDate) =
        period(month.atDay(1), month.atEndOfMonth(), settings, marks, today)

    /** Marca que hay que guardar al tocar un día: lo contrario de lo que muestra ahora, con la tarifa normal. */
    fun toggledMark(day: WorkDay): DayMark = DayMark(worked = !day.status.counts)

    /**
     * Semana que se paga en [payday]: si el pago llega de viernes a domingo es la misma semana;
     * si llega de lunes a jueves es la semana anterior.
     */
    fun weekPaidOn(payday: LocalDate): LocalDate {
        val start = weekStartOf(payday)
        return if (payday.dayOfWeek >= DayOfWeek.FRIDAY) start else start.minusWeeks(1)
    }

    /**
     * Día en que se espera el pago de la semana [weekStart] si pagan los [payDay]: de viernes a domingo
     * cae en la misma semana; de lunes a jueves, en la siguiente (lo contrario de [weekPaidOn]).
     */
    fun expectedPayday(weekStart: LocalDate, payDay: DayOfWeek): LocalDate {
        val paidWeek = if (payDay >= DayOfWeek.FRIDAY) weekStart else weekStart.plusWeeks(1)
        return paidWeek.plusDays(payDay.value - 1L)
    }

    /**
     * Días que tiene que cubrir el pago de la semana [weekStart]: desde que llega ([paidOn], o el día
     * esperado si todavía no se ha pagado) hasta el día antes del pago siguiente. Así un gasto del lunes
     * queda a cargo del pago del sábado anterior y no del de la semana que viene.
     * Sin día fijo de pago, el ciclo es la semana misma o los siete días desde que se pagó.
     */
    fun payCycle(weekStart: LocalDate, payDay: DayOfWeek?, paidOn: LocalDate? = null): PayCycle {
        val start = paidOn ?: payDay?.let { expectedPayday(weekStart, it) } ?: weekStart
        val end = payDay?.let { expectedPayday(weekStart.plusWeeks(1), it).minusDays(1) } ?: start.plusDays(6)
        return PayCycle(start, if (end.isBefore(start)) start else end)
    }

    /**
     * Ciclo de pago en el que cae [today]: desde el último día de pago (hoy incluido) hasta el día antes
     * del siguiente. Sin día fijo de pago es la semana de lunes a domingo.
     */
    fun currentPayCycle(today: LocalDate, payDay: DayOfWeek?): PayCycle {
        val start = payDay?.let { today.with(TemporalAdjusters.previousOrSame(it)) } ?: weekStartOf(today)
        return PayCycle(start, start.plusDays(6))
    }

    /** Ciclos de pago desde [current] (incluido) que empiezan a más tardar en [until]. */
    fun payCyclesFrom(current: PayCycle, until: LocalDate): List<PayCycle> =
        generateSequence(current) { PayCycle(it.start.plusWeeks(1), it.end.plusWeeks(1)) }
            .takeWhile { !it.start.isAfter(until) }
            .toList()

    /** Lunes de la semana que se paga en [cycle]; sin día fijo de pago, la semana misma del ciclo. */
    fun weekPaidIn(cycle: PayCycle, payDay: DayOfWeek?): LocalDate = if (payDay == null) cycle.start else weekPaidOn(cycle.start)

    /** Lunes de la semana de [date]. */
    fun weekStartOf(date: LocalDate): LocalDate = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    /** Mes al que pertenece la semana: el del jueves, como en el calendario ISO. */
    fun monthOfWeek(weekStart: LocalDate): YearMonth = YearMonth.from(weekStart.plusDays(3))

    /** Lunes de cada semana que toca el mes, aunque empiece en el mes anterior. */
    fun weekStartsIn(month: YearMonth): List<LocalDate> = generateSequence(weekStartOf(month.atDay(1))) { it.plusWeeks(1) }
        .takeWhile { !it.isAfter(month.atEndOfMonth()) }
        .toList()
}

/** Días que tiene que alcanzar un pago, del día en que llega al día antes del siguiente (ambos incluidos). */
data class PayCycle(val start: LocalDate, val end: LocalDate)

/** Configuración completa: cómo se gana, dónde se registra el pago y qué hacer con él. */
data class WorkProfile(
    val settings: WorkSettings,
    val categoryId: Long? = null,
    val accountId: Long? = null,
    /** Día de la semana en que normalmente pagan, o null si no hay día fijo. */
    val payDay: DayOfWeek? = DayOfWeek.SATURDAY,
    /** Al registrar el pago, crear un plan para que la plata rinda hasta el siguiente pago. */
    val autoPlan: Boolean = true,
    /** Avisos del sábado y del día de pago. */
    val reminders: Boolean = true,
    /** Meta a la que va una parte de cada pago, o null si no se aparta nada. */
    val savingsGoalId: Long? = null,
    /** Porcentaje del pago que se aparta para [savingsGoalId]. */
    val savingsPercent: Int = 0,
) {
    init {
        require(savingsPercent in 0..MAX_SAVINGS_PERCENT) { "El ahorro va de 0% a $MAX_SAVINGS_PERCENT%" }
    }

    /** Lo que se aparta de un pago de [paymentCents], redondeado a cientos de pesos; 0 si no hay meta. */
    fun savingsFor(paymentCents: Long): Long {
        if (savingsGoalId == null || savingsPercent == 0) return 0
        val raw = paymentCents * savingsPercent / 100
        return (raw + ROUND_TO / 2) / ROUND_TO * ROUND_TO
    }

    companion object {
        const val MAX_SAVINGS_PERCENT = 50
        private const val ROUND_TO = 100_00L
    }
}

/** Pago recibido por una semana de trabajo. */
data class WorkPayment(
    val weekStart: LocalDate,
    val transactionId: Long,
    val amountCents: Long,
    val paidOn: LocalDate,
    /** Plan "que rinda" creado con este pago, si se creó. */
    val planId: Long? = null,
    /** Lo que se apartó para la meta de ahorro con este pago (0 si nada). */
    val savedCents: Long = 0,
)
