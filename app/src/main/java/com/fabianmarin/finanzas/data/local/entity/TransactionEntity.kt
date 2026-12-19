package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.model.TransactionType
import kotlinx.serialization.Serializable

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("category_id"), Index("epoch_day"), Index("account_id")],
)
@Serializable
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    val type: TransactionType,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    /** Cuenta o bolsillo de donde sale o a donde entra la plata. */
    @ColumnInfo(name = "account_id") val accountId: Long,
    val note: String,
    /** Fecha del movimiento expresada en días desde 1970-01-01 (LocalDate.toEpochDay). */
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    /** true si el gasto salió de un pago agendado o de un gasto fijo: ya tenía la plata apartada. */
    @ColumnInfo(defaultValue = "0") val planned: Boolean = false,
)
