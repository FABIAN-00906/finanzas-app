package com.fabianmarin.finanzas.domain.debts

import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Aviso de una deuda que vence; [debtId] permite abrir el mensaje para cobrar. */
data class DebtReminder(val debtId: Long, val title: String, val text: String, val canCollect: Boolean) {
    val notificationId: Int get() = DebtReminders.NOTIFICATION_ID_OFFSET + debtId.toInt()
}

object DebtReminders {
    const val NOTIFICATION_ID_OFFSET = 4_000
    private val Spanish = Locale.forLanguageTag("es-CO")

    /**
     * Avisos del día: lo que me deben que vence hoy o ya se venció (con botón para cobrar)
     * y lo que debo que vence hoy o mañana.
     */
    fun compose(debts: List<Debt>, today: LocalDate, formatMoney: (Long) -> String): List<DebtReminder> = debts
        .filter { !it.isSettled && it.dueDate != null }
        .mapNotNull { debt ->
            val due = debt.dueDate ?: return@mapNotNull null
            val days = ChronoUnit.DAYS.between(today, due)
            val amount = formatMoney(debt.remainingCents)
            when (debt.direction) {
                DebtDirection.OWED_TO_ME -> when {
                    days == 0L -> DebtReminder(debt.id, "Hoy te paga ${debt.person}", "$amount. ¿Le mandas un recordatorio?", true)

                    days < 0L -> DebtReminder(
                        debt.id,
                        "${debt.person} te debe $amount",
                        "Se venció hace ${-days} ${if (days == -1L) "día" else "días"}. Cóbrale por WhatsApp.",
                        true,
                    )

                    else -> null
                }

                DebtDirection.I_OWE -> when (days) {
                    0L -> DebtReminder(debt.id, "Hoy le pagas a ${debt.person}", "$amount pendientes.", false)
                    1L -> DebtReminder(debt.id, "Mañana le pagas a ${debt.person}", "$amount pendientes.", false)
                    else -> null
                }
            }
        }

    /** Mensaje amable para cobrar por WhatsApp. */
    fun collectMessage(debt: Debt, today: LocalDate, formatMoney: (Long) -> String): String {
        val amount = formatMoney(debt.remainingCents)
        val firstName = debt.person.trim().substringBefore(' ')
        val due = debt.dueDate
        val dueText = when {
            due == null -> ""
            due.isBefore(today) -> " (quedamos para el ${dateText(due)})"
            due == today -> " (quedamos para hoy)"
            else -> " (quedamos para el ${dateText(due)})"
        }
        val reason = debt.note.takeIf { it.isNotBlank() }?.let { " de $it" }.orEmpty()
        return "Hola $firstName, ¿cómo vas? Te recuerdo los $amount$reason que quedaron pendientes$dueText. Quedo atento, gracias 🙌"
    }

    private fun dateText(date: LocalDate) = "${date.dayOfMonth} de ${date.month.getDisplayName(TextStyle.FULL, Spanish)}"
}
