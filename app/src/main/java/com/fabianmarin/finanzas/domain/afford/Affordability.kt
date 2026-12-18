package com.fabianmarin.finanzas.domain.afford

import com.fabianmarin.finanzas.domain.plan.PlanProgress

enum class AffordVerdict {
    /** Alcanza y quedan cubiertos los pagos que vienen. */
    YES,

    /** Alcanza, pero deja corto para los pagos que vienen o se come el plan. */
    TIGHT,

    /** No hay con qué. */
    NO,
}

/** Lo que pasaría si se hace un gasto de [amountCents] hoy. */
data class AffordResult(
    val verdict: AffordVerdict,
    val headline: String,
    /** Lo que quedaría en las cuentas. */
    val leftCents: Long,
    /** Lo que quedaría después de los pagos de los próximos 30 días (negativo = faltaría). */
    val leftAfterPaymentsCents: Long,
    /** Cuánto se podría gastar al día en el plan después de la compra, si hay plan. */
    val newDailyCents: Long?,
    val details: List<String>,
)

/** "¿Me alcanza?": cruza el valor de una compra con la plata, los pagos que vienen y el plan. */
object Affordability {

    fun check(
        amountCents: Long,
        availableCents: Long,
        upcomingPaymentsCents: Long,
        plan: PlanProgress?,
        formatMoney: (Long) -> String,
    ): AffordResult {
        require(amountCents > 0) { "El valor debe ser mayor que cero" }
        val left = availableCents - amountCents
        val afterPayments = left - upcomingPaymentsCents
        val planLeft = plan?.let { it.remainingCents - amountCents }
        val newDaily = plan?.let { progress -> (planLeft ?: 0).coerceAtLeast(0) / progress.remainingDays }

        val verdict = when {
            left < 0 -> AffordVerdict.NO
            afterPayments < 0 || (planLeft != null && planLeft < 0) -> AffordVerdict.TIGHT
            else -> AffordVerdict.YES
        }
        val headline = when (verdict) {
            AffordVerdict.YES -> "Sí te alcanza 🙌"
            AffordVerdict.TIGHT -> "Te alcanza, pero queda justo"
            AffordVerdict.NO -> "No te alcanza: te faltan ${formatMoney(-left)}"
        }
        val details = buildList {
            if (left >= 0) add("Te quedarían ${formatMoney(left)} en tus cuentas.")
            if (upcomingPaymentsCents > 0) {
                add(
                    if (afterPayments >= 0) {
                        "Después de los pagos del mes (${formatMoney(upcomingPaymentsCents)}) te sobrarían ${formatMoney(afterPayments)}."
                    } else {
                        "Para los pagos del mes (${formatMoney(upcomingPaymentsCents)}) te faltarían ${formatMoney(-afterPayments)}."
                    },
                )
            }
            if (plan != null && planLeft != null && newDaily != null) {
                add(
                    if (planLeft >= 0) {
                        "En ${plan.plan.name} podrías gastar ${formatMoney(newDaily)} al día por ${plan.remainingDays} días."
                    } else {
                        "Te pasarías de ${plan.plan.name} por ${formatMoney(-planLeft)}."
                    },
                )
            }
        }
        return AffordResult(verdict, headline, left, afterPayments, newDaily, details)
    }
}
