package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.RecurringTransactionEntity
import com.fabianmarin.finanzas.data.local.entity.RecurringTransactionRow
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringTransactionDao {
    @Query(
        """
        SELECT r.id, r.name, r.amount_cents, r.type, r.account_id, r.recurrence, r.anchor_day,
               r.next_epoch_day, r.active, r.category_id,
               c.name AS category_name, c.icon_key AS category_icon, c.color AS category_color
        FROM recurring_transactions r
        INNER JOIN categories c ON c.id = r.category_id
        ORDER BY r.active DESC, r.next_epoch_day, r.id
        """,
    )
    fun observeAll(): Flow<List<RecurringTransactionRow>>

    @Query("SELECT * FROM recurring_transactions WHERE active = 1 AND next_epoch_day <= :epochDay")
    suspend fun getDue(epochDay: Long): List<RecurringTransactionEntity>

    @Query("SELECT * FROM recurring_transactions WHERE id = :id")
    suspend fun getById(id: Long): RecurringTransactionEntity?

    @Upsert
    suspend fun upsert(entity: RecurringTransactionEntity)

    @Query("UPDATE recurring_transactions SET next_epoch_day = :nextEpochDay WHERE id = :id")
    suspend fun setNext(id: Long, nextEpochDay: Long)

    @Query("UPDATE recurring_transactions SET active = :active WHERE id = :id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("DELETE FROM recurring_transactions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
