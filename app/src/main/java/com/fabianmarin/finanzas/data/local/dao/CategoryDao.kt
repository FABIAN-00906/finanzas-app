package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.CategoryEntity
import com.fabianmarin.finanzas.data.local.entity.CategoryUsageRow
import com.fabianmarin.finanzas.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type, name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>

    /** Categorías visibles de un tipo; [includeId] se incluye aunque esté oculta (p. ej. al editar). */
    @Query(
        """
        SELECT * FROM categories
        WHERE type = :type AND (hidden = 0 OR id = :includeId)
        ORDER BY name COLLATE NOCASE
        """,
    )
    fun observeByType(type: TransactionType, includeId: Long): Flow<List<CategoryEntity>>

    /** Todas las categorías de un tipo, ocultas incluidas, con cuántos movimientos tiene cada una. */
    @Query(
        """
        SELECT c.*, COUNT(t.id) AS usage_count FROM categories c
        LEFT JOIN transactions t ON t.category_id = c.id
        WHERE c.type = :type
        GROUP BY c.id
        ORDER BY c.hidden, c.name COLLATE NOCASE
        """,
    )
    fun observeForManagement(type: TransactionType): Flow<List<CategoryUsageRow>>

    /** Categorías de un tipo ordenadas por cuántas veces se han usado (las favoritas primero). */
    @Query(
        """
        SELECT c.* FROM categories c
        LEFT JOIN transactions t ON t.category_id = c.id
        WHERE c.type = :type AND c.hidden = 0
        GROUP BY c.id
        ORDER BY COUNT(t.id) DESC, c.name COLLATE NOCASE
        """,
    )
    fun observeByUsage(type: TransactionType): Flow<List<CategoryEntity>>

    @Insert
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Upsert
    suspend fun upsert(category: CategoryEntity): Long

    @Query("UPDATE categories SET hidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean)

    @Query("SELECT COUNT(*) FROM transactions WHERE category_id = :id")
    suspend fun countTransactions(id: Long): Int

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)
}
