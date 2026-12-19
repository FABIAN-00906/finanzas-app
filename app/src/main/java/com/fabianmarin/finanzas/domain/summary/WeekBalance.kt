package com.fabianmarin.finanzas.domain.summary

import com.fabianmarin.finanzas.domain.work.PayCycle

/**
 * Cuentas de la semana en curso (del día de pago al día antes del siguiente): lo que quedó de antes,
 * lo que entró, lo que se gastó y lo que hay que apartar de este pago para lo agendado que viene.
 * Solo cuenta plata que ya se tiene.
 */
data class WeekBalance(
    val cycle: PayCycle,
    /** Plata que había al empezar la semana (lo que sobró de las anteriores; negativo si se debía). */
    val carriedOverCents: Long,
    val incomeCents: Long,
    val spentCents: Long,
    /** Pagos agendados y gastos fijos que vienen, con la parte que toca apartar esta semana. */
    val reserved: List<ReservedExpense>,
) {
    val reservedCents: Long get() = reserved.sumOf { it.thisWeekCents }

    /** Lo que queda libre después de apartar la parte de lo agendado que le toca a esta semana. */
    val leftoverCents: Long get() = carriedOverCents + incomeCents - spentCents - reservedCents
}
