package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.debts.Debt
import com.fabianmarin.finanzas.domain.debts.DebtDirection
import com.fabianmarin.finanzas.domain.debts.DebtPayment
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Plata prestada o fiada; lo abonado vive en `debt_payments`. */
@Entity(tableName = "debts")
@Serializable
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val person: String,
    val direction: DebtDirection,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "due_epoch_day") val dueEpochDay: Long?,
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "debt_payments",
    foreignKeys = [
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debt_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("debt_id")],
)
@Serializable
data class DebtPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "debt_id") val debtId: Long,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
) {
    fun toDomain() = DebtPayment(id, debtId, amountCents, LocalDate.ofEpochDay(epochDay), note)
}

/** Deuda con lo abonado calculado en la consulta. */
data class DebtRow(
    val id: Long,
    val person: String,
    val direction: DebtDirection,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "due_epoch_day") val dueEpochDay: Long?,
    val note: String,
    @ColumnInfo(name = "paid_cents") val paidCents: Long,
) {
    fun toDomain() = Debt(
        id = id,
        person = person,
        direction = direction,
        amountCents = amountCents,
        paidCents = paidCents,
        date = LocalDate.ofEpochDay(epochDay),
        dueDate = dueEpochDay?.let(LocalDate::ofEpochDay),
        note = note,
    )
}
