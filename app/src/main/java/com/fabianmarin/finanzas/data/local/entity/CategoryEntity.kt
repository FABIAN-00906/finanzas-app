package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    val color: Long,
    val type: TransactionType,
)

fun CategoryEntity.toDomain() = Category(id = id, name = name, iconKey = iconKey, color = color, type = type)

fun Category.toEntity() = CategoryEntity(id = id, name = name, iconKey = iconKey, color = color, type = type)
