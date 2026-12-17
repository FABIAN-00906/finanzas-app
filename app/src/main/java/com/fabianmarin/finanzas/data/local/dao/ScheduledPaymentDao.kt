package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.ScheduledPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.ScheduledPaymentRow
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduledPaymentDao {
    @Query(
        """
        SELECT p.id, p.name, p.amount_cents, p.due_epoch_day, p.recurrence, p.anchor_day, p.category_id,
               c.name AS category_name, c.icon_key AS category_icon, c.color AS category_color
        FROM scheduled_payments p
        INNER JOIN categories c ON c.id = p.category_id
        WHERE p.paid = 0
        ORDER BY p.due_epoch_day, p.id
        """,
    )
    fun observePending(): Flow<List<ScheduledPaymentRow>>

    /** Pagos pendientes que vencen hasta [epochDay] (incluido), para los recordatorios. */
    @Query(
        """
        SELECT p.id, p.name, p.amount_cents, p.due_epoch_day, p.recurrence, p.anchor_day, p.category_id,
               c.name AS category_name, c.icon_key AS category_icon, c.color AS category_color
        FROM scheduled_payments p
        INNER JOIN categories c ON c.id = p.category_id
        WHERE p.paid = 0 AND p.due_epoch_day <= :epochDay
        ORDER BY p.due_epoch_day, p.id
        """,
    )
    suspend fun getPendingUntil(epochDay: Long): List<ScheduledPaymentRow>

    @Query("SELECT * FROM scheduled_payments WHERE id = :id")
    suspend fun getById(id: Long): ScheduledPaymentEntity?

    @Upsert
    suspend fun upsert(payment: ScheduledPaymentEntity)

    @Query("DELETE FROM scheduled_payments WHERE id = :id")
    suspend fun deleteById(id: Long)
}
