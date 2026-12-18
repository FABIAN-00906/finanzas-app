package com.fabianmarin.finanzas.domain.budget

import java.time.YearMonth

/** Aviso de un presupuesto que llegó al 80% o se pasó. */
data class BudgetAlert(val categoryId: Long, val title: String, val text: String, val exceeded: Boolean) {
    /** Identificador estable de la notificación: el aviso de "te pasaste" reemplaza al de "vas en 80%". */
    val notificationId: Int get() = BudgetAlerts.NOTIFICATION_ID_OFFSET + categoryId.toInt()
}

object BudgetAlerts {
    const val NOTIFICATION_ID_OFFSET = 3_000

    /** Principio de las claves de un mes. */
    fun monthPrefix(month: YearMonth): String = "${month.year}-${month.monthValue}:"

    /** Clave con la que se recuerda que un aviso ya salió, para no repetirlo en el mes. */
    fun key(month: YearMonth, categoryId: Long, exceeded: Boolean): String =
        "${monthPrefix(month)}$categoryId:${if (exceeded) "pasado" else "80"}"

    /**
     * Los avisos que faltan por mandar este mes. Cada presupuesto avisa una vez al llegar al 80%
     * y otra vez si se pasa; si ya se pasó no se manda también el del 80%.
     */
    fun pending(
        progress: List<BudgetProgress>,
        month: YearMonth,
        alreadySent: Set<String>,
        formatMoney: (Long) -> String,
    ): List<Pair<String, BudgetAlert>> = progress.mapNotNull { budget ->
        val exceeded = when (budget.status) {
            BudgetStatus.EXCEEDED -> true
            BudgetStatus.WARNING -> false
            BudgetStatus.ON_TRACK -> return@mapNotNull null
        }
        val key = key(month, budget.category.id, exceeded)
        if (key in alreadySent) return@mapNotNull null
        val name = budget.category.name
        val alert = if (exceeded) {
            BudgetAlert(
                categoryId = budget.category.id,
                title = "🚨 Te pasaste en $name",
                text = "Llevas ${formatMoney(budget.spentCents)} de ${formatMoney(budget.limitCents)}: " +
                    "${formatMoney(-budget.remainingCents)} por encima.",
                exceeded = true,
            )
        } else {
            BudgetAlert(
                categoryId = budget.category.id,
                title = "⚠️ Vas en el ${(budget.ratio * 100).toInt()}% de $name",
                text = "Te quedan ${formatMoney(budget.remainingCents)} de ${formatMoney(budget.limitCents)} para el resto del mes.",
                exceeded = false,
            )
        }
        key to alert
    }
}
