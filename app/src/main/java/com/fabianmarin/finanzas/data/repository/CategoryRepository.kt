package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.DefaultCategories
import com.fabianmarin.finanzas.data.local.dao.CategoryDao
import com.fabianmarin.finanzas.data.local.entity.toDomain
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CategoryRepository(private val dao: CategoryDao) {

    fun observeAll(): Flow<List<Category>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeByType(type: TransactionType): Flow<List<Category>> =
        dao.observeByType(type).map { list -> list.map { it.toDomain() } }

    fun observeByUsage(type: TransactionType): Flow<List<Category>> =
        dao.observeByUsage(type).map { list -> list.map { it.toDomain() } }

    /** Inserta las categorías predeterminadas si la base de datos está vacía. */
    suspend fun ensureDefaults() {
        if (dao.count() == 0) dao.insertAll(DefaultCategories.all)
    }
}
