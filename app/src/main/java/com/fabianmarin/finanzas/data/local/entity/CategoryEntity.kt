package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import kotlinx.serialization.Serializable

@Entity(tableName = "categories")
@Serializable
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    val color: Long,
    val type: TransactionType,
    /** Las categorías ocultas no aparecen al registrar, pero conservan sus movimientos. */
    @ColumnInfo(defaultValue = "0") val hidden: Boolean = false,
)

fun CategoryEntity.toDomain() = Category(id = id, name = name, iconKey = iconKey, color = color, type = type, hidden = hidden)

fun Category.toEntity() = CategoryEntity(id = id, name = name, iconKey = iconKey, color = color, type = type, hidden = hidden)
