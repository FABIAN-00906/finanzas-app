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

/** Estado de un plan en un día concreto. */
data class PlanProgress(
    val plan: SpendingPlan,
    val spentCents: Long,
    val spentTodayCents: Long,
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
    val remainingCents: Long get() = plan.amountCents - spentCents
    val leftTodayCents: Long get() = dailyAllowanceCents - spentTodayCents
    val idealDailyCents: Long get() = plan.amountCents / totalDays
    val moneyProgress: Float get() = (spentCents.toFloat() / plan.amountCents).coerceIn(0f, 1f)
    val timeProgress: Float get() = elapsedDays.toFloat() / totalDays

    val status: PlanStatus
        get() = when {
            spentCents >= plan.amountCents -> PlanStatus.OVER
            spentCents > idealDailyCents * elapsedDays -> PlanStatus.CAREFUL
            else -> PlanStatus.ON_TRACK
        }
}

object PlanCalculator {

    fun progress(
        plan: SpendingPlan,
        spentCents: Long,
        spentTodayCents: Long,
        today: LocalDate = LocalDate.now(),
    ): PlanProgress {
        val totalDays = (ChronoUnit.DAYS.between(plan.startDate, plan.endDate) + 1).toInt().coerceAtLeast(1)
        val clampedToday = today.coerceIn(plan.startDate, plan.endDate)
        val elapsedDays = (ChronoUnit.DAYS.between(plan.startDate, clampedToday) + 1).toInt().coerceIn(1, totalDays)
        val remainingDays = (totalDays - elapsedDays + 1).coerceAtLeast(1)

        // Lo disponible al empezar el día se reparte entre los días que faltan.
        val availableAtStartOfToday = (plan.amountCents - (spentCents - spentTodayCents)).coerceAtLeast(0)
        val dailyAllowance = availableAtStartOfToday / remainingDays

        val pacePerDay = spentCents.toDouble() / elapsedDays
        val runOutDate = if (pacePerDay <= 0.0) {
            null
        } else {
            val daysThatLast = (plan.amountCents / pacePerDay).toLong()
            plan.startDate.plusDays((daysThatLast - 1).coerceAtLeast(0)).takeIf { it.isBefore(plan.endDate) }
        }

        return PlanProgress(
            plan = plan,
            spentCents = spentCents,
            spentTodayCents = spentTodayCents,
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
