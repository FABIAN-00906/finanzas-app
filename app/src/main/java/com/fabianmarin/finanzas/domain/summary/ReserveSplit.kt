package com.fabianmarin.finanzas.domain.summary

import com.fabianmarin.finanzas.domain.work.PayCycle
import com.fabianmarin.finanzas.domain.work.UpcomingExpense

/** Lo que se espera recibir en un ciclo de pago: el pago registrado o, si no ha llegado, lo que se calcula ganar. */
data class ExpectedPay(val cycle: PayCycle, val amountCents: Long)

/** Un gasto que viene y la parte que se aparta del pago de esta semana para cubrirlo. */
data class ReservedExpense(val expense: UpcomingExpense, val thisWeekCents: Long) {
    /** Lo que se cubre con los pagos que todavía no llegan. */
    val laterCents: Long get() = expense.amountCents - thisWeekCents
}

object ReserveSplitter {
    /** Las partes que quedan para los pagos siguientes se redondean a cientos de pesos. */
    private const val ROUND_TO = 100_00L

    /**
     * Reparte cada gasto entre los pagos que llegan antes de que venza, en proporción a lo que se espera
     * ganar en cada uno. [pays] empieza por el ciclo en curso: lo que no alcanzan a cubrir los pagos
     * siguientes se aparta de este. Si no hay con qué calcular lo que se gana, se reparte por partes iguales.
     *
     * No guarda nada: la semana siguiente lo apartado ya está en lo que sobró, y su parte se vuelve a calcular.
     */
    fun split(expenses: List<UpcomingExpense>, pays: List<ExpectedPay>): List<ReservedExpense> {
        require(pays.isNotEmpty()) { "Falta el ciclo de pago en curso" }
        return expenses.map { expense ->
            val eligible = pays.filterIndexed { index, pay -> index == 0 || !pay.cycle.start.isAfter(expense.date) }
            val total = eligible.sumOf { it.amountCents.coerceAtLeast(0) }
            val later = eligible.drop(1).sumOf { pay ->
                val share = if (total > 0) {
                    expense.amountCents * pay.amountCents.coerceAtLeast(0) / total
                } else {
                    expense.amountCents / eligible.size
                }
                share / ROUND_TO * ROUND_TO
            }
            ReservedExpense(expense, expense.amountCents - later)
        }
    }
}
