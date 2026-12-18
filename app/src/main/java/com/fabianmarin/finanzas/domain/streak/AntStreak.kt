package com.fabianmarin.finanzas.domain.streak

import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.recap.RecapCalculator
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Racha de días seguidos sin gastos hormiga (gastos pequeños, menos de $20.000). */
data class AntStreak(
    /** Días seguidos hasta hoy sin gastos hormiga. */
    val currentDays: Int,
    /** La racha más larga de la ventana que se revisó. */
    val bestDays: Int,
    /** Si hoy ya hubo un gasto hormiga (la racha volvió a cero). */
    val brokenToday: Boolean,
) {
    val message: String
        get() = when {
            brokenToday -> "Hoy cayó un gasto hormiga. Mañana arrancas de nuevo 💪"
            currentDays == 0 -> "Empieza hoy tu racha sin gastos hormiga"
            currentDays >= bestDays && currentDays > 1 -> "¡Tu mejor racha! Sigue así"
            else -> "Tu mejor racha: ${days(bestDays)}"
        }

    companion object {
        /** Cuántos días hacia atrás se revisan. */
        const val WINDOW_DAYS = 90L

        fun days(count: Int): String = if (count == 1) "1 día" else "$count días"
    }
}

object AntStreakCalculator {

    /**
     * Cuenta los días desde el primer movimiento registrado (o el inicio de la ventana) hasta hoy.
     * Un día rompe la racha si tiene al menos un gasto por debajo de [RecapCalculator.SMALL_EXPENSE_CENTS].
     */
    fun compute(transactions: List<Transaction>, today: LocalDate): AntStreak {
        val windowStart = today.minusDays(AntStreak.WINDOW_DAYS - 1)
        val inWindow = transactions.filter { it.date in windowStart..today }
        val firstDay = inWindow.minOfOrNull { it.date } ?: return AntStreak(currentDays = 0, bestDays = 0, brokenToday = false)
        val antDays = inWindow
            .filter { it.type == TransactionType.EXPENSE && it.amountCents < RecapCalculator.SMALL_EXPENSE_CENTS }
            .map { it.date }
            .toSortedSet()

        var best = 0
        var run = 0
        var day = firstDay
        while (!day.isAfter(today)) {
            run = if (day in antDays) 0 else run + 1
            best = maxOf(best, run)
            day = day.plusDays(1)
        }
        val current = antDays.lastOrNull()?.let { ChronoUnit.DAYS.between(it, today).toInt() } ?: run
        return AntStreak(currentDays = current, bestDays = best, brokenToday = today in antDays)
    }
}
