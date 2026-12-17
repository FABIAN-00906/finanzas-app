package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Pago agendado ("tengo que pagar tal día tal cantidad"). */
@Entity(
    tableName = "scheduled_payments",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("category_id"), Index("due_epoch_day")],
)
@Serializable
data class ScheduledPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    /** Próxima fecha pendiente, en días desde 1970-01-01. */
    @ColumnInfo(name = "due_epoch_day") val dueEpochDay: Long,
    val recurrence: Recurrence,
    /** Día del mes elegido al crear el pago, para los pagos mensuales. */
    @ColumnInfo(name = "anchor_day") val anchorDay: Int,
    /** Solo aplica a pagos de una vez: true cuando ya se pagó. */
    val paid: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** Pago agendado unido con los datos de su categoría. */
data class ScheduledPaymentRow(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "due_epoch_day") val dueEpochDay: Long,
    val recurrence: Recurrence,
    @ColumnInfo(name = "anchor_day") val anchorDay: Int,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "category_icon") val categoryIcon: String,
    @ColumnInfo(name = "category_color") val categoryColor: Long,
) {
    fun toDomain() = ScheduledPayment(
        id = id,
        name = name,
        amountCents = amountCents,
        category = Category(categoryId, categoryName, categoryIcon, categoryColor, TransactionType.EXPENSE),
        dueDate = LocalDate.ofEpochDay(dueEpochDay),
        recurrence = recurrence,
        anchorDay = anchorDay,
    )
}
