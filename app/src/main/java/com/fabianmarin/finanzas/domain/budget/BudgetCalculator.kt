package com.fabianmarin.finanzas.domain.budget

import com.fabianmarin.finanzas.domain.model.Budget
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.CategoryTotal

enum class BudgetStatus { ON_TRACK, WARNING, EXCEEDED }

/** Avance de un presupuesto: cuánto se ha gastado frente al límite definido. */
data class BudgetProgress(
    val budgetId: Long,
    val category: Category,
    val limitCents: Long,
    val spentCents: Long,
) {
    val remainingCents: Long get() = limitCents - spentCents

    /** Proporción gastada (0.0 = nada, 1.0 = límite alcanzado, puede superar 1.0). */
    val ratio: Float get() = if (limitCents > 0) spentCents.toFloat() / limitCents else 0f

    val status: BudgetStatus
        get() = when {
            ratio > 1f -> BudgetStatus.EXCEEDED
            ratio >= BudgetCalculator.WARNING_THRESHOLD -> BudgetStatus.WARNING
            else -> BudgetStatus.ON_TRACK
        }
}

/** Resumen mensual: ingresos, total presupuestado y total gastado. */
data class BudgetSummary(
    val incomeCents: Long,
    val budgetedCents: Long,
    val spentInBudgetsCents: Long,
    val totalExpenseCents: Long,
) {
    /** Ingresos que aún no se han asignado a ningún presupuesto. */
    val unassignedCents: Long get() = incomeCents - budgetedCents

    val ratio: Float get() = if (budgetedCents > 0) spentInBudgetsCents.toFloat() / budgetedCents else 0f

    /** Dinero que queda del mes considerando todos los gastos reales. */
    val availableCents: Long get() = incomeCents - totalExpenseCents
}

object BudgetCalculator {
    const val WARNING_THRESHOLD = 0.8f

    /**
     * Cruza los presupuestos con los gastos por categoría. Los resultados se ordenan del más
     * comprometido al menos comprometido para mostrar primero lo que requiere atención.
     */
    fun progress(
        budgets: List<Budget>,
        categories: List<Category>,
        expenseTotals: List<CategoryTotal>,
    ): List<BudgetProgress> {
        val categoriesById = categories.associateBy { it.id }
        val spentByCategory = expenseTotals.associate { it.category.id to it.totalCents }
        return budgets
            .mapNotNull { budget ->
                val category = categoriesById[budget.categoryId] ?: return@mapNotNull null
                BudgetProgress(
                    budgetId = budget.id,
                    category = category,
                    limitCents = budget.limitCents,
                    spentCents = spentByCategory[budget.categoryId] ?: 0L,
                )
            }
            .sortedByDescending { it.ratio }
    }

    fun summary(
        progress: List<BudgetProgress>,
        incomeCents: Long,
        totalExpenseCents: Long,
    ) = BudgetSummary(
        incomeCents = incomeCents,
        budgetedCents = progress.sumOf { it.limitCents },
        spentInBudgetsCents = progress.sumOf { it.spentCents },
        totalExpenseCents = totalExpenseCents,
    )
}
