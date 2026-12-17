package com.fabianmarin.finanzas.domain.model

import java.time.LocalDate

/** Categoría que agrupa movimientos (por ejemplo "Mercado" o "Salario"). */
data class Category(
    val id: Long,
    val name: String,
    val iconKey: String,
    val color: Long,
    val type: TransactionType,
    val hidden: Boolean = false,
)

/** Movimiento de dinero. Los montos se guardan en centavos para evitar errores de redondeo. */
data class Transaction(
    val id: Long,
    val amountCents: Long,
    val type: TransactionType,
    val category: Category,
    val note: String,
    val date: LocalDate,
    val accountId: Long = 0,
)

/** Límite de gasto mensual asignado a una categoría. */
data class Budget(
    val id: Long,
    val categoryId: Long,
    val yearMonth: Int,
    val limitCents: Long,
)

/** Categoría junto con cuántos movimientos la usan (para administrarlas). */
data class CategoryUsage(
    val category: Category,
    val usageCount: Int,
) {
    /** Solo se puede borrar si no tiene movimientos; si los tiene, se oculta. */
    val canDelete: Boolean get() = usageCount == 0
}

/** Total acumulado de una categoría en un periodo. */
data class CategoryTotal(
    val category: Category,
    val totalCents: Long,
)

/** Monto que debe alcanzar desde [startDate] hasta [endDate] (ambas incluidas). */
data class SpendingPlan(
    val id: Long,
    val name: String,
    val amountCents: Long,
    val startDate: LocalDate,
    val endDate: LocalDate,
)
