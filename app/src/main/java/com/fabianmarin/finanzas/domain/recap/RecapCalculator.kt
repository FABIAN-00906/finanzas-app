package com.fabianmarin.finanzas.domain.recap

import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import kotlin.math.roundToInt

enum class RecapPeriod { DAY, MONTH }

/** Un consejo con su nivel de prioridad (menor número = más importante). */
data class Advice(val emoji: String, val title: String, val message: String, val priority: Int)

data class RecapReport(
    val period: RecapPeriod,
    /** Gastos del periodo en orden cronológico. */
    val expenses: List<Transaction>,
    val totalExpenseCents: Long,
    val totalIncomeCents: Long,
    val topCategory: CategoryTotal?,
    val topCategoryShare: Float,
    val biggestExpense: Transaction?,
    val previousExpenseCents: Long,
    /** Variación frente al periodo anterior (0.2 = 20 % más). Null si no hay con qué comparar. */
    val changeVsPrevious: Float?,
    /** Suma de gastos pequeños ("gastos hormiga"). */
    val smallExpensesCents: Long,
    val advice: List<Advice>,
) {
    val savingsCents: Long get() = totalIncomeCents - totalExpenseCents
    val savingsRate: Float get() = if (totalIncomeCents > 0) savingsCents.toFloat() / totalIncomeCents else 0f
}

object RecapCalculator {
    /** Gastos por debajo de este valor ($ 20.000) se consideran "hormiga". */
    const val SMALL_EXPENSE_CENTS = 20_000_00L

    fun compute(current: List<Transaction>, previous: List<Transaction>, period: RecapPeriod): RecapReport {
        val expenses = current.filter { it.type == TransactionType.EXPENSE }.sortedBy { it.date }
        val totalExpense = expenses.sumOf { it.amountCents }
        val totalIncome = current.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
        val previousExpense = previous.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }

        val topCategory = expenses
            .groupBy { it.category.id }
            .map { (_, items) -> CategoryTotal(items.first().category, items.sumOf { it.amountCents }) }
            .maxByOrNull { it.totalCents }
        val topShare = if (totalExpense > 0 && topCategory != null) topCategory.totalCents.toFloat() / totalExpense else 0f
        val change = if (previousExpense > 0) (totalExpense - previousExpense).toFloat() / previousExpense else null
        val small = expenses.filter { it.amountCents < SMALL_EXPENSE_CENTS }.sumOf { it.amountCents }

        val report = RecapReport(
            period = period,
            expenses = expenses,
            totalExpenseCents = totalExpense,
            totalIncomeCents = totalIncome,
            topCategory = topCategory,
            topCategoryShare = topShare,
            biggestExpense = expenses.maxByOrNull { it.amountCents },
            previousExpenseCents = previousExpense,
            changeVsPrevious = change,
            smallExpensesCents = small,
            advice = emptyList(),
        )
        return report.copy(advice = adviceFor(report))
    }

    /** Reglas sencillas y explicables para dar consejos a partir del informe. */
    fun adviceFor(report: RecapReport): List<Advice> {
        val periodName = if (report.period == RecapPeriod.DAY) "ayer" else "el mes pasado"
        val advice = mutableListOf<Advice>()

        if (report.expenses.isEmpty()) {
            advice += Advice(
                "🎉",
                if (report.period == RecapPeriod.DAY) "¡Día sin gastos!" else "Sin gastos registrados",
                "No registraste gastos en este periodo. Si sí gastaste, anótalo para que tus números sean reales.",
                0,
            )
            return advice
        }

        if (report.totalIncomeCents > 0 && report.totalExpenseCents > report.totalIncomeCents) {
            advice += Advice(
                "🚨",
                "Gastaste más de lo que entró",
                "Tus gastos superaron tus ingresos. Empieza recortando en ${report.topCategory?.category?.name ?: "tu mayor gasto"}.",
                1,
            )
        } else if (report.totalIncomeCents > 0 && report.savingsRate >= 0.2f) {
            advice += Advice(
                "💪",
                "¡Gran trabajo ahorrando!",
                "Guardaste el ${percent(report.savingsRate)} de tus ingresos. Considera apartarlo antes de gastarlo.",
                4,
            )
        }

        val top = report.topCategory
        if (top != null && report.topCategoryShare >= 0.4f && report.expenses.size > 1) {
            advice += Advice(
                "🎯",
                "${top.category.name} se lleva la mayor parte",
                "Representa el ${percent(report.topCategoryShare)} de tus gastos. Ponle un presupuesto para controlarlo.",
                2,
            )
        }

        report.changeVsPrevious?.let { change ->
            if (change >= 0.2f) {
                advice += Advice("📈", "Gastaste más que $periodName", "Tus gastos subieron ${percent(change)}. Revisa qué cambió.", 2)
            } else if (change <= -0.1f) {
                advice += Advice("📉", "Gastaste menos que $periodName", "Bajaste tus gastos un ${percent(-change)}. ¡Sigue así!", 3)
            }
        }

        if (report.totalExpenseCents > 0 &&
            report.smallExpensesCents.toFloat() / report.totalExpenseCents >= 0.25f &&
            report.expenses.count { it.amountCents < SMALL_EXPENSE_CENTS } >= 3
        ) {
            advice += Advice(
                "🐜",
                "Ojo con los gastos hormiga",
                "Los gastos pequeños suman el ${percent(
                    report.smallExpensesCents.toFloat() / report.totalExpenseCents,
                )} del total. Juntos pesan.",
                2,
            )
        }

        if (advice.isEmpty()) {
            advice += Advice(
                "✨",
                "Vas por buen camino",
                "Tus gastos se ven equilibrados. Crea un plan para que la plata rinda y sigue registrando todo.",
                5,
            )
        }
        return advice.sortedBy { it.priority }.take(3)
    }

    private fun percent(value: Float): String = "${(value * 100).roundToInt()} %"
}
