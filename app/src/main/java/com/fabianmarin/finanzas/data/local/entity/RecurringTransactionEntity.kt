package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.recurring.RecurringTransaction
import java.time.LocalDate
import kotlinx.serialization.Serializable

@Entity(
    tableName = "recurring_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("category_id"), Index("account_id"), Index("next_epoch_day")],
)
@Serializable
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    val type: TransactionType,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "account_id") val accountId: Long,
    val recurrence: Recurrence,
    @ColumnInfo(name = "anchor_day") val anchorDay: Int,
    @ColumnInfo(name = "next_epoch_day") val nextEpochDay: Long,
    val active: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

data class RecurringTransactionRow(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    val type: TransactionType,
    @ColumnInfo(name = "account_id") val accountId: Long,
    val recurrence: Recurrence,
    @ColumnInfo(name = "anchor_day") val anchorDay: Int,
    @ColumnInfo(name = "next_epoch_day") val nextEpochDay: Long,
    val active: Boolean,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "category_icon") val categoryIcon: String,
    @ColumnInfo(name = "category_color") val categoryColor: Long,
) {
    fun toDomain() = RecurringTransaction(
        id = id,
        name = name,
        amountCents = amountCents,
        type = type,
        category = Category(categoryId, categoryName, categoryIcon, categoryColor, type),
        accountId = accountId,
        recurrence = recurrence,
        anchorDay = anchorDay,
        nextDate = LocalDate.ofEpochDay(nextEpochDay),
        active = active,
    )
}
