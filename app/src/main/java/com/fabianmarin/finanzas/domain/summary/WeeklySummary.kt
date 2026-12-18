package com.fabianmarin.finanzas.domain.summary

import com.fabianmarin.finanzas.domain.model.CategoryTotal

/** Lo de la semana para el aviso del domingo. */
data class WeeklySummary(
    val incomeCents: Long,
    val expenseCents: Long,
    /** Lo ganado en Mi trabajo (null si no está configurado). */
    val workEarnedCents: Long?,
    val topCategory: CategoryTotal?,
    /** Gastos de la semana anterior, para comparar. */
    val previousExpenseCents: Long,
) {
    val leftCents: Long get() = incomeCents - expenseCents
}

data class WeeklySummaryMessage(val title: String, val text: String)

object WeeklySummaryComposer {
    const val NOTIFICATION_ID = 5

    /** null si la semana no tuvo movimientos: no tiene sentido avisar. */
    fun compose(summary: WeeklySummary, formatMoney: (Long) -> String): WeeklySummaryMessage? {
        if (summary.incomeCents == 0L && summary.expenseCents == 0L && (summary.workEarnedCents ?: 0L) == 0L) return null
        val left = summary.leftCents
        val title = when {
            left > 0 -> "🎉 Esta semana te quedaron ${formatMoney(left)}"
            left < 0 -> "Esta semana gastaste ${formatMoney(-left)} más de lo que entró"
            else -> "Tu semana quedó en cero"
        }
        val parts = buildList {
            summary.workEarnedCents?.takeIf { it > 0 }?.let { add("Te hiciste ${formatMoney(it)} trabajando") }
            add("entraron ${formatMoney(summary.incomeCents)} y gastaste ${formatMoney(summary.expenseCents)}")
            summary.topCategory?.takeIf {
                it.totalCents > 0
            }?.let { add("lo que más se llevó fue ${it.category.name} (${formatMoney(it.totalCents)})") }
            comparison(summary, formatMoney)?.let(::add)
        }
        val text = parts.joinToString(", ").replaceFirstChar { it.uppercase() } + "."
        return WeeklySummaryMessage(title, text)
    }

    private fun comparison(summary: WeeklySummary, formatMoney: (Long) -> String): String? {
        val previous = summary.previousExpenseCents
        if (previous <= 0) return null
        val difference = summary.expenseCents - previous
        return when {
            difference < 0 -> "${formatMoney(-difference)} menos que la semana pasada 👏"
            difference > 0 -> "${formatMoney(difference)} más que la semana pasada"
            else -> null
        }
    }
}
