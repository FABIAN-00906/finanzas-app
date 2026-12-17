package com.fabianmarin.finanzas.domain.payments

import com.fabianmarin.finanzas.domain.model.Category
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Cada cuánto se repite un pago. */
enum class Recurrence(val label: String) {
    NONE("Una vez"),
    WEEKLY("Cada semana"),
    MONTHLY("Cada mes"),
    ;

    /** Fecha siguiente a [date], o null si no se repite. [anchorDay] es el día del mes elegido originalmente. */
    fun next(date: LocalDate, anchorDay: Int): LocalDate? = when (this) {
        NONE -> null
        WEEKLY -> date.plusWeeks(1)
        MONTHLY -> YearMonth.from(date).plusMonths(1).atAnchorDay(anchorDay)
    }
}

/**
 * Pago agendado. Para los pagos recurrentes [dueDate] es la próxima fecha pendiente y
 * [anchorDay] el día del mes elegido originalmente (así un pago del 31 vuelve al 31 tras febrero).
 */
data class ScheduledPayment(
    val id: Long,
    val name: String,
    val amountCents: Long,
    val category: Category,
    val dueDate: LocalDate,
    val recurrence: Recurrence,
    val anchorDay: Int,
) {
    /** Fecha en la que vence el pago siguiente al actual, o null si no se repite. */
    fun nextDueDate(): LocalDate? = recurrence.next(dueDate, anchorDay)
}

/** Día [anchorDay] del mes, ajustado al último día si el mes es más corto. */
fun YearMonth.atAnchorDay(anchorDay: Int): LocalDate = atDay(anchorDay.coerceIn(1, lengthOfMonth()))

enum class DueStatus { OVERDUE, TODAY, THIS_WEEK, LATER }

/** Una fecha concreta en la que toca pagar (un pago recurrente genera varias). */
data class PaymentOccurrence(
    val payment: ScheduledPayment,
    val date: LocalDate,
    /** true solo para la primera fecha pendiente, que es la que se puede marcar como pagada. */
    val isNext: Boolean,
    val status: DueStatus,
    val daysUntil: Long,
    /** Plata que falta para cubrir este pago con lo disponible (0 si alcanza). */
    val shortfallCents: Long,
) {
    val isCovered: Boolean get() = shortfallCents == 0L
}

data class ScheduleSummary(
    val occurrences: List<PaymentOccurrence>,
    val availableCents: Long,
    val totalDueCents: Long,
    /** Lo que falta para cubrir todos los pagos listados (0 si alcanza). */
    val shortfallCents: Long,
    val horizonEnd: LocalDate,
) {
    val leftoverCents: Long get() = (availableCents - totalDueCents).coerceAtLeast(0)
    val nextOccurrence: PaymentOccurrence? get() = occurrences.firstOrNull()
}

object PaymentScheduleCalculator {
    /** Por defecto se miran los pagos de los próximos 30 días. */
    const val DEFAULT_HORIZON_DAYS = 30L

    /** Fechas pendientes de un pago desde su vencimiento actual hasta [until] (incluida). */
    fun occurrences(payment: ScheduledPayment, until: LocalDate): List<LocalDate> {
        val dates = mutableListOf(payment.dueDate)
        var current = payment
        while (true) {
            val next = current.nextDueDate() ?: break
            if (next.isAfter(until)) break
            dates += next
            current = current.copy(dueDate = next)
        }
        return dates
    }

    /**
     * Ordena los pagos por fecha y reparte la plata disponible entre ellos, del más próximo
     * al más lejano, para decir cuáles se alcanzan a cubrir y cuánto falta.
     * Cada pago aparece al menos una vez (su próxima fecha, aunque sea lejana); las repeticiones
     * de los pagos recurrentes solo se proyectan hasta [horizonDays] días.
     */
    fun compute(
        payments: List<ScheduledPayment>,
        availableCents: Long,
        today: LocalDate,
        horizonDays: Long = DEFAULT_HORIZON_DAYS,
    ): ScheduleSummary {
        val horizonEnd = today.plusDays(horizonDays)
        val pending = payments
            .flatMap { payment ->
                occurrences(payment, horizonEnd)
                    .mapIndexed { index, date -> Triple(payment, date, index == 0) }
            }
            .sortedWith(compareBy({ it.second }, { it.first.id }))

        var remaining = availableCents
        val occurrences = pending.map { (payment, date, isNext) ->
            val covered = remaining.coerceAtLeast(0).coerceAtMost(payment.amountCents)
            remaining -= payment.amountCents
            val days = ChronoUnit.DAYS.between(today, date)
            PaymentOccurrence(
                payment = payment,
                date = date,
                isNext = isNext,
                status = statusFor(days),
                daysUntil = days,
                shortfallCents = payment.amountCents - covered,
            )
        }
        val totalDue = occurrences.sumOf { it.payment.amountCents }
        return ScheduleSummary(
            occurrences = occurrences,
            availableCents = availableCents,
            totalDueCents = totalDue,
            shortfallCents = occurrences.sumOf { it.shortfallCents },
            horizonEnd = horizonEnd,
        )
    }

    private fun statusFor(daysUntil: Long): DueStatus = when {
        daysUntil < 0 -> DueStatus.OVERDUE
        daysUntil == 0L -> DueStatus.TODAY
        daysUntil <= 7 -> DueStatus.THIS_WEEK
        else -> DueStatus.LATER
    }
}
