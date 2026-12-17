package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.accounts.Transfer
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Cuenta o bolsillo donde está la plata (efectivo, Nequi, banco...). */
@Entity(tableName = "accounts")
@Serializable
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    val color: Long,
    /** Plata que ya tenía la cuenta antes de empezar a registrar movimientos. */
    @ColumnInfo(name = "initial_balance_cents") val initialBalanceCents: Long,
    val archived: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** Plata que se mueve de una cuenta a otra. No es ingreso ni gasto: el total no cambia. */
@Entity(
    tableName = "transfers",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["from_account_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["to_account_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("from_account_id"), Index("to_account_id"), Index("epoch_day")],
)
@Serializable
data class TransferEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "from_account_id") val fromAccountId: Long,
    @ColumnInfo(name = "to_account_id") val toAccountId: Long,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    val note: String,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** Cuenta con su saldo actual calculado en la consulta. */
data class AccountBalanceRow(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    val color: Long,
    @ColumnInfo(name = "initial_balance_cents") val initialBalanceCents: Long,
    val archived: Boolean,
    @ColumnInfo(name = "balance_cents") val balanceCents: Long,
) {
    fun toDomain() = Account(id, name, iconKey, color, initialBalanceCents, archived, balanceCents)
}

/** Transferencia con los nombres de sus cuentas. */
data class TransferRow(
    val id: Long,
    @ColumnInfo(name = "from_account_id") val fromAccountId: Long,
    @ColumnInfo(name = "from_name") val fromName: String,
    @ColumnInfo(name = "to_account_id") val toAccountId: Long,
    @ColumnInfo(name = "to_name") val toName: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    val note: String,
) {
    fun toDomain() = Transfer(id, fromAccountId, fromName, toAccountId, toName, amountCents, LocalDate.ofEpochDay(epochDay), note)
}
