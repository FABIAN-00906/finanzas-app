package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.CategoryUsage
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate

/** Fila resultante de unir un movimiento con su categoría. */
data class TransactionDetailRow(
    val id: Long,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    val type: TransactionType,
    val note: String,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "account_id") val accountId: Long,
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "category_icon") val categoryIcon: String,
    @ColumnInfo(name = "category_color") val categoryColor: Long,
) {
    fun toDomain() = Transaction(
        id = id,
        amountCents = amountCents,
        type = type,
        category = Category(categoryId, categoryName, categoryIcon, categoryColor, type),
        note = note,
        date = LocalDate.ofEpochDay(epochDay),
        accountId = accountId,
    )
}

/** Total por categoría en un rango de fechas. */
data class CategoryTotalRow(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    val color: Long,
    val type: TransactionType,
    @ColumnInfo(name = "total_cents") val totalCents: Long,
) {
    fun toDomain() = CategoryTotal(Category(id, name, iconKey, color, type), totalCents)
}

/** Categoría con la cantidad de movimientos que la usan. */
data class CategoryUsageRow(
    @Embedded val category: CategoryEntity,
    @ColumnInfo(name = "usage_count") val usageCount: Int,
) {
    fun toDomain() = CategoryUsage(category.toDomain(), usageCount)
}

/** Movimiento con nombres de categoría y cuenta, para exportar a CSV. */
data class CsvTransactionRow(
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    val type: TransactionType,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    val note: String,
    @ColumnInfo(name = "category_name") val categoryName: String,
    @ColumnInfo(name = "account_name") val accountName: String,
)
