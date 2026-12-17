package com.fabianmarin.finanzas.domain.reminders

import com.fabianmarin.finanzas.domain.payments.DueStatus
import com.fabianmarin.finanzas.domain.payments.PaymentScheduleCalculator
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import com.fabianmarin.finanzas.domain.plan.PlanProgress
import com.fabianmarin.finanzas.domain.plan.PlanStatus
import com.fabianmarin.finanzas.util.MoneyFormatter
import java.time.LocalDate

enum class ReminderKind { PAYMENT, PLAN }

/** Contenido de una notificación, sin depender de Android para poder probarlo. */
data class Reminder(
    /** Identificador estable: un aviso nuevo del mismo pago reemplaza al anterior. */
    val id: Int,
    val kind: ReminderKind,
    val title: String,
    val text: String,
)

object ReminderComposer {
    const val PLAN_REMINDER_ID = 1
    private const val PAYMENT_ID_OFFSET = 1_000

    /**
     * Arma los avisos del día: pagos vencidos, de hoy y de mañana (indicando si la plata alcanza)
     * y una alerta si el plan "que rinda" va rápido o se acabó.
     */
    fun compose(
        payments: List<ScheduledPayment>,
        availableCents: Long,
        plan: PlanProgress?,
        today: LocalDate,
    ): List<Reminder> {
        val tomorrow = today.plusDays(1)
        val summary = PaymentScheduleCalculator.compute(payments, availableCents, today)
        val paymentReminders = summary.occurrences
            .filter { it.isNext && !it.date.isAfter(tomorrow) }
            .map { occurrence ->
                val payment = occurrence.payment
                val amount = MoneyFormatter.format(payment.amountCents)
                val title = when (occurrence.status) {
                    DueStatus.OVERDUE -> "⚠️ ${payment.name} está vencido"
                    DueStatus.TODAY -> "Hoy pagas ${payment.name}"
                    else -> "Mañana pagas ${payment.name}"
                }
                val coverage = if (occurrence.isCovered) {
                    "Te alcanza con lo que tienes."
                } else {
                    "Te faltan ${MoneyFormatter.format(occurrence.shortfallCents)} para cubrirlo."
                }
                Reminder(
                    id = PAYMENT_ID_OFFSET + payment.id.toInt(),
                    kind = ReminderKind.PAYMENT,
                    title = title,
                    text = "$amount. $coverage",
                )
            }
        return paymentReminders + listOfNotNull(plan?.let(::planReminder))
    }

    private fun planReminder(progress: PlanProgress): Reminder? = when (progress.status) {
        PlanStatus.ON_TRACK -> null
        PlanStatus.CAREFUL -> Reminder(
            id = PLAN_REMINDER_ID,
            kind = ReminderKind.PLAN,
            title = "Vas un poco rápido con ${progress.plan.name}",
            text = "Hoy puedes gastar ${MoneyFormatter.format(progress.dailyAllowanceCents.coerceAtLeast(0))} para que la plata te alcance.",
        )
        PlanStatus.OVER -> Reminder(
            id = PLAN_REMINDER_ID,
            kind = ReminderKind.PLAN,
            title = "Se acabó la plata de ${progress.plan.name}",
            text = "Revisa tus gastos o ajusta el plan para lo que queda del periodo.",
        )
    }
}
