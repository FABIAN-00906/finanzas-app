package com.fabianmarin.finanzas.domain.summary

import com.fabianmarin.finanzas.domain.work.PayCycle
import com.fabianmarin.finanzas.domain.work.UpcomingExpense

/**
 * Cuentas de la semana en curso (del día de pago al día antes del siguiente): lo que quedó de antes,
 * lo que entró, lo que se gastó y lo agendado que falta pagar. Solo cuenta plata que ya se tiene.
 */
data class WeekBalance(
    val cycle: PayCycle,
    /** Plata que había al empezar la semana (lo que sobró de las anteriores; negativo si se debía). */
    val carriedOverCents: Long,
    val incomeCents: Long,
    val spentCents: Long,
    /** Pagos agendados y gastos fijos que vencen esta semana y no se han pagado. */
    val upcoming: List<UpcomingExpense>,
) {
    val upcomingCents: Long get() = upcoming.sumOf { it.amountCents }

    /** Lo que queda libre después de apartar lo agendado. */
    val leftoverCents: Long get() = carriedOverCents + incomeCents - spentCents - upcomingCents
}
