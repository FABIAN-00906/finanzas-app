package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.CategoryTotalRow
import com.fabianmarin.finanzas.data.local.entity.TransactionDetailRow
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.domain.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query(
        """
        SELECT t.id, t.amount_cents, t.type, t.note, t.epoch_day, t.category_id,
               c.name AS category_name, c.icon_key AS category_icon, c.color AS category_color
        FROM transactions t
        INNER JOIN categories c ON c.id = t.category_id
        WHERE t.epoch_day BETWEEN :startEpochDay AND :endEpochDay
        ORDER BY t.epoch_day DESC, t.created_at DESC
        """,
    )
    fun observeBetween(startEpochDay: Long, endEpochDay: Long): Flow<List<TransactionDetailRow>>

    @Query(
        """
        SELECT t.id, t.amount_cents, t.type, t.note, t.epoch_day, t.category_id,
               c.name AS category_name, c.icon_key AS category_icon, c.color AS category_color
        FROM transactions t
        INNER JOIN categories c ON c.id = t.category_id
        ORDER BY t.epoch_day DESC, t.created_at DESC
        LIMIT :limit
        """,
    )
    fun observeRecent(limit: Int): Flow<List<TransactionDetailRow>>

    @Query(
        """
        SELECT c.id, c.name, c.icon_key, c.color, c.type, SUM(t.amount_cents) AS total_cents
        FROM transactions t
        INNER JOIN categories c ON c.id = t.category_id
        WHERE t.type = :type AND t.epoch_day BETWEEN :startEpochDay AND :endEpochDay
        GROUP BY c.id
        ORDER BY total_cents DESC
        """,
    )
    fun observeTotalsByCategory(
        type: TransactionType,
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<CategoryTotalRow>>

    @Query(
        """
        SELECT COALESCE(SUM(amount_cents), 0) FROM transactions
        WHERE type = :type AND epoch_day BETWEEN :startEpochDay AND :endEpochDay
        """,
    )
    fun observeSum(type: TransactionType, startEpochDay: Long, endEpochDay: Long): Flow<Long>

    /** Plata disponible: todos los ingresos menos todos los gastos registrados. */
    @Query(
        """
        SELECT COALESCE(SUM(CASE WHEN type = 'INCOME' THEN amount_cents ELSE -amount_cents END), 0)
        FROM transactions
        """,
    )
    fun observeBalance(): Flow<Long>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Upsert
    suspend fun upsert(transaction: TransactionEntity): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
