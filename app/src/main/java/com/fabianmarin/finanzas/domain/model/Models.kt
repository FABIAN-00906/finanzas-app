package com.fabianmarin.finanzas.domain.model

import java.time.LocalDate

/** Categoría que agrupa movimientos (por ejemplo "Mercado" o "Salario"). */
data class Category(
    val id: Long,
    val name: String,
    val iconKey: String,
    val color: Long,
    val type: TransactionType,
)

/** Movimiento de dinero. Los montos se guardan en centavos para evitar errores de redondeo. */
data class Transaction(
    val id: Long,
    val amountCents: Long,
    val type: TransactionType,
    val category: Category,
    val note: String,
    val date: LocalDate,
)

/** Límite de gasto mensual asignado a una categoría. */
data class Budget(
    val id: Long,
    val categoryId: Long,
    val yearMonth: Int,
    val limitCents: Long,
)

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
