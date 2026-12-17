package com.fabianmarin.finanzas.domain.recurring

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import java.time.LocalDate

/** Movimiento que se registra solo cada semana o cada mes (salario, arriendo, suscripciones). */
data class RecurringTransaction(
    val id: Long,
    val name: String,
    val amountCents: Long,
    val type: TransactionType,
    val category: Category,
    val accountId: Long,
    val recurrence: Recurrence,
    val anchorDay: Int,
    /** Próxima fecha en que se registrará. */
    val nextDate: LocalDate,
    val active: Boolean,
)

/** Resultado de ponerse al día con un movimiento fijo. */
data class CatchUp(
    /** Fechas que ya llegaron y hay que registrar. */
    val dueDates: List<LocalDate>,
    /** Nueva próxima fecha después de registrar. */
    val nextDate: LocalDate,
)

object RecurringScheduler {
    /** Evita registrar cientos de movimientos si la app no se abrió en mucho tiempo. */
    const val MAX_CATCH_UP = 24

    /**
     * Calcula qué fechas ya vencieron (hasta [today], incluida) y cuál es la próxima.
     * Si la app estuvo cerrada varios periodos se registran todos los que faltan, con un tope.
     */
    fun catchUp(nextDate: LocalDate, recurrence: Recurrence, anchorDay: Int, today: LocalDate): CatchUp {
        val due = mutableListOf<LocalDate>()
        var current = nextDate
        while (!current.isAfter(today) && due.size < MAX_CATCH_UP) {
            due += current
            current = recurrence.next(current, anchorDay) ?: break
        }
        // Si se alcanzó el tope, la próxima fecha salta al primer periodo futuro.
        while (!current.isAfter(today)) {
            current = recurrence.next(current, anchorDay) ?: break
        }
        return CatchUp(due, current)
    }
}
