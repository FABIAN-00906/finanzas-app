package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.fabianmarin.finanzas.data.local.entity.CategoryEntity
import com.fabianmarin.finanzas.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY type, name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY name COLLATE NOCASE")
    fun observeByType(type: TransactionType): Flow<List<CategoryEntity>>

    /** Categorías de un tipo ordenadas por cuántas veces se han usado (las favoritas primero). */
    @Query(
        """
        SELECT c.* FROM categories c
        LEFT JOIN transactions t ON t.category_id = c.id
        WHERE c.type = :type
        GROUP BY c.id
        ORDER BY COUNT(t.id) DESC, c.name COLLATE NOCASE
        """,
    )
    fun observeByUsage(type: TransactionType): Flow<List<CategoryEntity>>

    @Insert
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}
