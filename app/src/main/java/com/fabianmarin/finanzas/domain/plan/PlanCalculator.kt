package com.fabianmarin.finanzas.domain.plan

import com.fabianmarin.finanzas.domain.model.SpendingPlan
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class PlanStatus {
    /** Se ha gastado igual o menos de lo esperado para la fecha. */
    ON_TRACK,

    /** Se va más rápido de lo ideal, pero aún queda dinero. */
    CAREFUL,

    /** Ya se gastó todo el monto del plan. */
    OVER,
}

/**
 * Estado de un plan en un día concreto. La plata de los pagos agendados y gastos fijos que caen
 * dentro del plan ([committedCents]) queda apartada: el resto ([budgetCents]) es lo que hay para el día a día.
 */
data class PlanProgress(
    val plan: SpendingPlan,
    /** Gastos del día a día desde que empezó el plan (sin los pagos agendados ni los gastos fijos). */
    val spentCents: Long,
    val spentTodayCents: Long,
    /** Pagos agendados y gastos fijos dentro del plan: los que ya se pagaron y los que faltan. */
    val committedCents: Long,
    /** De [committedCents], lo que todavía falta por pagar. */
    val reservedCents: Long,
    val totalDays: Int,
    /** Días transcurridos contando hoy. */
    val elapsedDays: Int,
    /** Días que faltan contando hoy. */
    val remainingDays: Int,
    /** Lo que se puede gastar hoy para que la plata alcance (repartiendo lo que había al iniciar el día). */
    val dailyAllowanceCents: Long,
    /** Último día que alcanzaría la plata al ritmo actual, o null si alcanza para todo el plan. */
    val runOutDate: LocalDate?,
) {
    /** Lo que queda para el día a día después de apartar los pagos. */
    val budgetCents: Long get() = (plan.amountCents - committedCents).coerceAtLeast(0)
    val remainingCents: Long get() = budgetCents - spentCents
    val leftTodayCents: Long get() = dailyAllowanceCents - spentTodayCents
    val idealDailyCents: Long get() = budgetCents / totalDays
    val moneyProgress: Float get() = if (budgetCents == 0L) 1f else (spentCents.toFloat() / budgetCents).coerceIn(0f, 1f)
    val timeProgress: Float get() = elapsedDays.toFloat() / totalDays

    val status: PlanStatus
        get() = when {
            spentCents >= budgetCents -> PlanStatus.OVER
            spentCents > idealDailyCents * elapsedDays -> PlanStatus.CAREFUL
            else -> PlanStatus.ON_TRACK
        }
}

object PlanCalculator {

    /**
     * [spentCents] y [spentTodayCents] son los gastos del día a día; [committedCents] los pagos agendados
     * y gastos fijos que caen dentro del plan, y [reservedCents] la parte de ellos que falta por pagar.
     */
    fun progress(
        plan: SpendingPlan,
        spentCents: Long,
        spentTodayCents: Long,
        today: LocalDate = LocalDate.now(),
        committedCents: Long = 0,
        reservedCents: Long = 0,
    ): PlanProgress {
        val totalDays = (ChronoUnit.DAYS.between(plan.startDate, plan.endDate) + 1).toInt().coerceAtLeast(1)
        val clampedToday = today.coerceIn(plan.startDate, plan.endDate)
        val elapsedDays = (ChronoUnit.DAYS.between(plan.startDate, clampedToday) + 1).toInt().coerceIn(1, totalDays)
        val remainingDays = (totalDays - elapsedDays + 1).coerceAtLeast(1)
        val budget = (plan.amountCents - committedCents).coerceAtLeast(0)

        // Lo disponible al empezar el día se reparte entre los días que faltan.
        val availableAtStartOfToday = (budget - (spentCents - spentTodayCents)).coerceAtLeast(0)
        val dailyAllowance = availableAtStartOfToday / remainingDays

        val pacePerDay = spentCents.toDouble() / elapsedDays
        val runOutDate = if (pacePerDay <= 0.0) {
            null
        } else {
            val daysThatLast = (budget / pacePerDay).toLong()
            plan.startDate.plusDays((daysThatLast - 1).coerceAtLeast(0)).takeIf { it.isBefore(plan.endDate) }
        }

        return PlanProgress(
            plan = plan,
            spentCents = spentCents,
            spentTodayCents = spentTodayCents,
            committedCents = committedCents,
            reservedCents = reservedCents,
            totalDays = totalDays,
            elapsedDays = elapsedDays,
            remainingDays = remainingDays,
            dailyAllowanceCents = dailyAllowance,
            runOutDate = runOutDate,
        )
    }

    private fun LocalDate.coerceIn(min: LocalDate, max: LocalDate): LocalDate = when {
        isBefore(min) -> min
        isAfter(max) -> max
        else -> this
    }
}
