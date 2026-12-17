package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.DefaultCategories
import com.fabianmarin.finanzas.data.local.dao.CategoryDao
import com.fabianmarin.finanzas.data.local.entity.CategoryEntity
import com.fabianmarin.finanzas.data.local.entity.toDomain
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.CategoryUsage
import com.fabianmarin.finanzas.domain.model.TransactionType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class CategoryRepository @Inject constructor(private val dao: CategoryDao) {

    fun observeAll(): Flow<List<Category>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    /** Categorías visibles para registrar; [alwaysInclude] se muestra aunque esté oculta (al editar). */
    fun observeByType(type: TransactionType, alwaysInclude: Long? = null): Flow<List<Category>> =
        dao.observeByType(type, alwaysInclude ?: NO_ID).map { list -> list.map { it.toDomain() } }

    fun observeByUsage(type: TransactionType): Flow<List<Category>> =
        dao.observeByUsage(type).map { list -> list.map { it.toDomain() } }

    fun observeForManagement(type: TransactionType): Flow<List<CategoryUsage>> =
        dao.observeForManagement(type).map { rows -> rows.map { it.toDomain() } }

    /** Inserta las categorías predeterminadas si la base de datos está vacía. */
    suspend fun ensureDefaults() {
        if (dao.count() == 0) dao.insertAll(DefaultCategories.all)
    }

    suspend fun save(id: Long?, name: String, iconKey: String, color: Long, type: TransactionType) {
        val existing = id?.let { dao.getById(it) }
        dao.upsert(
            CategoryEntity(
                id = existing?.id ?: 0,
                name = name.trim(),
                iconKey = iconKey,
                color = color,
                // El tipo de una categoría existente no cambia para no mezclar ingresos con gastos.
                type = existing?.type ?: type,
                hidden = existing?.hidden ?: false,
            ),
        )
    }

    suspend fun setHidden(id: Long, hidden: Boolean) = dao.setHidden(id, hidden)

    /** Borra la categoría si no tiene movimientos. Devuelve false si no se pudo. */
    suspend fun delete(id: Long): Boolean {
        if (dao.countTransactions(id) > 0) return false
        dao.deleteById(id)
        return true
    }

    private companion object {
        const val NO_ID = -1L
    }
}
