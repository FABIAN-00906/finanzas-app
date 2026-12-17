package com.fabianmarin.finanzas.domain.goals

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Meta de ahorro: plata que se va apartando para algo (un viaje, un celular, el colchón). */
data class SavingsGoal(
    val id: Long,
    val name: String,
    val iconKey: String,
    val color: Long,
    val targetCents: Long,
    val savedCents: Long,
    /** Fecha límite opcional para lograrla. */
    val deadline: LocalDate?,
    /** Día en que se creó; sirve para saber qué parte del plazo ya pasó. */
    val createdOn: LocalDate,
)

/** Abono (positivo) o retiro (negativo) de una meta. */
data class GoalContribution(
    val id: Long,
    val goalId: Long,
    val amountCents: Long,
    val date: LocalDate,
    val note: String,
)

enum class GoalStatus {
    /** Ya se juntó todo. */
    COMPLETED,

    /** Va a tiempo: lo ahorrado alcanza la proporción del tiempo transcurrido. */
    ON_TRACK,

    /** Va atrasada respecto al tiempo que lleva. */
    BEHIND,

    /** La fecha límite pasó sin completarla. */
    OVERDUE,

    /** No tiene fecha límite. */
    NO_DEADLINE,
}

data class GoalProgress(
    /** Entre 0 y 1. */
    val fraction: Float,
    val remainingCents: Long,
    val status: GoalStatus,
    /** Cuánto apartar cada mes para llegar a la fecha, o null si no aplica. */
    val monthlySuggestionCents: Long?,
    /** Meses que faltan hasta la fecha límite (mínimo 1), o null sin fecha. */
    val monthsLeft: Long?,
)

object GoalCalculator {

    /** Progreso de [goal] en [today] y si va a tiempo para su fecha límite. */
    fun progress(goal: SavingsGoal, today: LocalDate): GoalProgress {
        val saved = goal.savedCents.coerceAtLeast(0)
        val remaining = (goal.targetCents - saved).coerceAtLeast(0)
        val fraction = if (goal.targetCents <= 0) 1f else (saved.toFloat() / goal.targetCents).coerceIn(0f, 1f)
        val deadline = goal.deadline

        if (remaining == 0L) return GoalProgress(1f, 0, GoalStatus.COMPLETED, null, null)
        if (deadline == null) return GoalProgress(fraction, remaining, GoalStatus.NO_DEADLINE, null, null)
        if (today.isAfter(deadline)) return GoalProgress(fraction, remaining, GoalStatus.OVERDUE, null, null)

        val monthsLeft = monthsBetween(today, deadline)
        val suggestion = ceilDiv(remaining, monthsLeft)
        val totalDays = ChronoUnit.DAYS.between(goal.createdOn, deadline).coerceAtLeast(1)
        val elapsedDays = ChronoUnit.DAYS.between(goal.createdOn, today).coerceIn(0, totalDays)
        val expectedFraction = elapsedDays.toFloat() / totalDays
        val status = if (fraction + TOLERANCE >= expectedFraction) GoalStatus.ON_TRACK else GoalStatus.BEHIND
        return GoalProgress(fraction, remaining, status, suggestion, monthsLeft)
    }

    /** Meses que faltan contando el mes en curso; un plazo de pocos días cuenta como un mes. */
    internal fun monthsBetween(from: LocalDate, to: LocalDate): Long {
        val months = ChronoUnit.MONTHS.between(from, to)
        val hasRemainder = from.plusMonths(months).isBefore(to)
        return (months + if (hasRemainder) 1 else 0).coerceAtLeast(1)
    }

    private fun ceilDiv(value: Long, divisor: Long): Long = (value + divisor - 1) / divisor

    /** Margen para no marcar como atrasada una meta por unos pocos días. */
    private const val TOLERANCE = 0.05f
}
