package com.fabianmarin.finanzas.domain.accounts

import java.time.LocalDate

data class Account(
    val id: Long,
    val name: String,
    val iconKey: String,
    val color: Long,
    val initialBalanceCents: Long,
    val archived: Boolean,
    /** Saldo actual: inicial + ingresos − gastos ± transferencias. */
    val balanceCents: Long,
)

data class Transfer(
    val id: Long,
    val fromAccountId: Long,
    val fromName: String,
    val toAccountId: Long,
    val toName: String,
    val amountCents: Long,
    val date: LocalDate,
    val note: String,
)

/** Por qué no se puede hacer una transferencia, o null si es válida. */
enum class TransferError(val message: String) {
    SAME_ACCOUNT("Elige dos cuentas distintas"),
    INVALID_AMOUNT("Ingresa un monto válido"),
}

object TransferValidator {
    fun validate(fromId: Long?, toId: Long?, amountCents: Long?): TransferError? = when {
        fromId == null || toId == null || fromId == toId -> TransferError.SAME_ACCOUNT
        amountCents == null || amountCents <= 0 -> TransferError.INVALID_AMOUNT
        else -> null
    }
}
