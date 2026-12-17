package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.SpendingPlanEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpendingPlanDao {
    /** Plan vigente en la fecha indicada (el más reciente si hay varios). */
    @Query(
        """
        SELECT * FROM spending_plans
        WHERE :epochDay BETWEEN start_epoch_day AND end_epoch_day
        ORDER BY created_at DESC
        LIMIT 1
        """,
    )
    fun observeActive(epochDay: Long): Flow<SpendingPlanEntity?>

    @Query("SELECT * FROM spending_plans WHERE id = :id")
    suspend fun getById(id: Long): SpendingPlanEntity?

    @Upsert
    suspend fun upsert(plan: SpendingPlanEntity)

    @Query("DELETE FROM spending_plans WHERE id = :id")
    suspend fun deleteById(id: Long)
}
