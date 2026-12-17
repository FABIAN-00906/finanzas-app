package com.fabianmarin.finanzas.data.local

import com.fabianmarin.finanzas.data.local.entity.CategoryEntity
import com.fabianmarin.finanzas.domain.model.TransactionType.EXPENSE
import com.fabianmarin.finanzas.domain.model.TransactionType.INCOME

/** Categorías con las que se inicializa la base de datos la primera vez. */
object DefaultCategories {
    val all: List<CategoryEntity> = listOf(
        CategoryEntity(name = "Alimentación", iconKey = "restaurant", color = 0xFFF59E0B, type = EXPENSE),
        CategoryEntity(name = "Mercado", iconKey = "cart", color = 0xFF84CC16, type = EXPENSE),
        CategoryEntity(name = "Transporte", iconKey = "car", color = 0xFF0EA5E9, type = EXPENSE),
        CategoryEntity(name = "Vivienda", iconKey = "home", color = 0xFF6366F1, type = EXPENSE),
        CategoryEntity(name = "Servicios", iconKey = "bolt", color = 0xFFF97316, type = EXPENSE),
        CategoryEntity(name = "Salud", iconKey = "health", color = 0xFFEF4444, type = EXPENSE),
        CategoryEntity(name = "Educación", iconKey = "school", color = 0xFF8B5CF6, type = EXPENSE),
        CategoryEntity(name = "Entretenimiento", iconKey = "movie", color = 0xFFEC4899, type = EXPENSE),
        CategoryEntity(name = "Ropa", iconKey = "clothes", color = 0xFF14B8A6, type = EXPENSE),
        CategoryEntity(name = "Deudas", iconKey = "card", color = 0xFF64748B, type = EXPENSE),
        CategoryEntity(name = "Mascotas", iconKey = "pets", color = 0xFFA16207, type = EXPENSE),
        CategoryEntity(name = "Otros gastos", iconKey = "more", color = 0xFF94A3B8, type = EXPENSE),
        CategoryEntity(name = "Salario", iconKey = "payments", color = 0xFF16A34A, type = INCOME),
        CategoryEntity(name = "Freelance", iconKey = "work", color = 0xFF0F766E, type = INCOME),
        CategoryEntity(name = "Ventas", iconKey = "store", color = 0xFF2563EB, type = INCOME),
        CategoryEntity(name = "Inversiones", iconKey = "trending", color = 0xFF7C3AED, type = INCOME),
        CategoryEntity(name = "Regalos", iconKey = "gift", color = 0xFFDB2777, type = INCOME),
        CategoryEntity(name = "Otros ingresos", iconKey = "money", color = 0xFF65A30D, type = INCOME),
    )
}
