package com.fabianmarin.finanzas.domain.model

/** Naturaleza de un movimiento de dinero. */
enum class TransactionType {
    INCOME,
    EXPENSE,
    ;

    val label: String
        get() = when (this) {
            INCOME -> "Ingreso"
            EXPENSE -> "Gasto"
        }
}
