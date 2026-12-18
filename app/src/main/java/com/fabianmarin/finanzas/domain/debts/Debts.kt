package com.fabianmarin.finanzas.domain.debts

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Hacia dónde va la plata de una deuda. */
enum class DebtDirection(val label: String) {
    /** Le presté a alguien o me quedó debiendo: me tienen que pagar. */
    OWED_TO_ME("Me deben"),

    /** Me prestaron o compré fiado: tengo que pagar. */
    I_OWE("Debo"),
}

/** Plata prestada o fiada con una persona. */
data class Debt(
    val id: Long,
    val person: String,
    val direction: DebtDirection,
    val amountCents: Long,
    /** Lo que ya se abonó. */
    val paidCents: Long,
    val date: LocalDate,
    /** Fecha en que quedaron de pagar, si hay una. */
    val dueDate: LocalDate?,
    val note: String,
) {
    val remainingCents: Long get() = (amountCents - paidCents).coerceAtLeast(0)
    val isSettled: Boolean get() = paidCents >= amountCents
    val fraction: Float get() = if (amountCents <= 0) 1f else (paidCents.toFloat() / amountCents).coerceIn(0f, 1f)
}

/** Abono a una deuda. */
data class DebtPayment(val id: Long, val debtId: Long, val amountCents: Long, val date: LocalDate, val note: String)

enum class DebtStatus { SETTLED, OVERDUE, DUE_SOON, PENDING }

/** Totales de lo que me deben y lo que debo, sin contar las deudas ya saldadas. */
data class DebtSummary(val owedToMeCents: Long, val iOweCents: Long, val pendingCount: Int) {
    /** Positivo si me deben más de lo que debo. */
    val netCents: Long get() = owedToMeCents - iOweCents
}

object DebtCalculator {
    /** Días antes del vencimiento en que una deuda pasa a "pronto". */
    const val DUE_SOON_DAYS = 3L

    fun status(debt: Debt, today: LocalDate): DebtStatus {
        val due = debt.dueDate
        return when {
            debt.isSettled -> DebtStatus.SETTLED
            due == null -> DebtStatus.PENDING
            due.isBefore(today) -> DebtStatus.OVERDUE
            ChronoUnit.DAYS.between(today, due) <= DUE_SOON_DAYS -> DebtStatus.DUE_SOON
            else -> DebtStatus.PENDING
        }
    }

    fun summary(debts: List<Debt>): DebtSummary {
        val pending = debts.filterNot { it.isSettled }
        return DebtSummary(
            owedToMeCents = pending.filter { it.direction == DebtDirection.OWED_TO_ME }.sumOf { it.remainingCents },
            iOweCents = pending.filter { it.direction == DebtDirection.I_OWE }.sumOf { it.remainingCents },
            pendingCount = pending.size,
        )
    }

    /** Pendientes primero (las vencidas y más próximas arriba) y las saldadas al final. */
    fun sorted(debts: List<Debt>, today: LocalDate): List<Debt> = debts.sortedWith(
        compareBy<Debt>({ it.isSettled }, { status(it, today) != DebtStatus.OVERDUE }, { it.dueDate ?: LocalDate.MAX }, { -it.id }),
    )

    /** Un abono no puede pasar de lo que falta. */
    fun isValidPayment(debt: Debt, amountCents: Long): Boolean = amountCents in 1..debt.remainingCents
}
