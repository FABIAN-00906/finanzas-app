package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.model.Budget
import kotlinx.serialization.Serializable

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["category_id", "year_month"], unique = true)],
)
@Serializable
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    /** Mes del presupuesto con formato numérico yyyyMM, por ejemplo 202612. */
    @ColumnInfo(name = "year_month") val yearMonth: Int,
    @ColumnInfo(name = "limit_cents") val limitCents: Long,
)

fun BudgetEntity.toDomain() = Budget(id = id, categoryId = categoryId, yearMonth = yearMonth, limitCents = limitCents)

fun Budget.toEntity() = BudgetEntity(id = id, categoryId = categoryId, yearMonth = yearMonth, limitCents = limitCents)
