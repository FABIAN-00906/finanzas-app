package com.fabianmarin.finanzas.ui.recap

import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.recap.RecapReport

/** Cada cartita del recap. */
sealed interface RecapPage {
    data object Intro : RecapPage
    data class Expense(val transaction: Transaction, val position: Int, val total: Int) : RecapPage
    data object HiddenExpenses : RecapPage
    data object TopCategory : RecapPage
    data object Comparison : RecapPage
    data object FinalReport : RecapPage
}

/** Máximo de cartitas individuales; el resto se resume en una sola para no hacerlo eterno. */
const val MAX_EXPENSE_CARDS = 25

/** Arma la secuencia de cartitas a partir del informe. */
fun RecapReport.toPages(): List<RecapPage> = buildList {
    add(RecapPage.Intro)
    val shown = expenses.take(MAX_EXPENSE_CARDS)
    shown.forEachIndexed { index, transaction ->
        add(RecapPage.Expense(transaction, position = index + 1, total = expenses.size))
    }
    if (expenses.size > shown.size) add(RecapPage.HiddenExpenses)
    if (topCategory != null && expenses.size > 1) add(RecapPage.TopCategory)
    if (previousExpenseCents > 0 || totalIncomeCents > 0) add(RecapPage.Comparison)
    add(RecapPage.FinalReport)
}
