package com.fabianmarin.finanzas.domain.widget

import com.fabianmarin.finanzas.domain.plan.PlanProgress

/** Lo que muestra el widget de la pantalla de inicio. */
data class WidgetSummary(
    val title: String,
    val amountCents: Long,
    val subtitle: String,
    /** True si el monto principal ya está en negativo (te pasaste o no hay plata). */
    val isNegative: Boolean,
)

object WidgetSummaryComposer {

    /**
     * Con un plan activo muestra cuánto se puede gastar hoy; sin plan, la plata disponible en todas las cuentas.
     * [formatMoney] llega como parámetro para que la regla no dependa del formato regional.
     */
    fun compose(progress: PlanProgress?, totalBalanceCents: Long, spentTodayCents: Long, formatMoney: (Long) -> String): WidgetSummary {
        if (progress != null) {
            val left = progress.leftTodayCents
            return WidgetSummary(
                title = "Hoy puedes gastar",
                amountCents = left,
                subtitle = if (left < 0) {
                    "Te pasaste hoy · quedan ${progress.remainingDays} días de ${progress.plan.name}"
                } else {
                    "Quedan ${progress.remainingDays} días de ${progress.plan.name}"
                },
                isNegative = left < 0,
            )
        }
        return WidgetSummary(
            title = "Plata disponible",
            amountCents = totalBalanceCents,
            subtitle = if (spentTodayCents > 0) "Hoy llevas ${formatMoney(spentTodayCents)} en gastos" else "Hoy no has registrado gastos",
            isNegative = totalBalanceCents < 0,
        )
    }
}
