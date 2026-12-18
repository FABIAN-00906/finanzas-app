package com.fabianmarin.finanzas.domain.work

import java.time.LocalDate
import java.time.YearMonth

/** Lo de un mes en el resumen del año. */
data class WorkMonthSummary(
    val month: YearMonth,
    /** Lo ganado en los días trabajados hasta hoy. */
    val earnedCents: Long,
    val workedDays: Int,
    /** Lo que falta por trabajar en el mes (solo el mes actual y los siguientes). */
    val projectedCents: Long,
    /** Pagos registrados en el mes (por la fecha en que llegaron). */
    val paidCents: Long,
)

data class WorkYearSummary(val year: Int, val months: List<WorkMonthSummary>) {
    val earnedCents: Long get() = months.sumOf { it.earnedCents }
    val projectedCents: Long get() = months.sumOf { it.projectedCents }
    val workedDays: Int get() = months.sumOf { it.workedDays }
    val paidCents: Long get() = months.sumOf { it.paidCents }

    /** El mes en que más se ganó, o null si no se ha ganado nada. */
    val bestMonth: WorkMonthSummary? get() = months.filter { it.earnedCents > 0 }.maxByOrNull { it.earnedCents }

    /** Promedio por mes contando solo los meses en que se trabajó. */
    val monthlyAverageCents: Long get() = months.filter { it.workedDays > 0 }.let { worked ->
        if (worked.isEmpty()) 0 else worked.sumOf { it.earnedCents } / worked.size
    }
}

object WorkYear {
    fun summary(
        year: Int,
        settings: WorkSettings,
        marks: Map<LocalDate, DayMark>,
        payments: List<WorkPayment>,
        today: LocalDate,
    ): WorkYearSummary {
        val paidByMonth = payments.groupBy { YearMonth.from(it.paidOn) }.mapValues { (_, list) -> list.sumOf { it.amountCents } }
        val months = (1..12).map { value ->
            val month = YearMonth.of(year, value)
            val period = WorkCalendar.month(month, settings, marks, today)
            WorkMonthSummary(
                month = month,
                earnedCents = period.earnedCents,
                workedDays = period.workedDays,
                projectedCents = period.projectedCents,
                paidCents = paidByMonth[month] ?: 0,
            )
        }
        return WorkYearSummary(year, months)
    }
}
