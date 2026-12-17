package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.GoalContributionEntity
import com.fabianmarin.finanzas.data.local.entity.SavingsGoalEntity
import com.fabianmarin.finanzas.data.local.entity.SavingsGoalRow
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsGoalDao {
    @Query(
        """
        SELECT g.*, COALESCE(SUM(c.amount_cents), 0) AS saved_cents
        FROM savings_goals g
        LEFT JOIN goal_contributions c ON c.goal_id = g.id
        GROUP BY g.id
        ORDER BY (COALESCE(SUM(c.amount_cents), 0) >= g.target_cents), g.deadline_epoch_day IS NULL, g.deadline_epoch_day, g.id
        """,
    )
    fun observeAll(): Flow<List<SavingsGoalRow>>

    @Query("SELECT COALESCE(SUM(amount_cents), 0) FROM goal_contributions")
    fun observeTotalSaved(): Flow<Long>

    @Query("SELECT COALESCE(SUM(amount_cents), 0) FROM goal_contributions WHERE goal_id = :goalId")
    suspend fun savedCents(goalId: Long): Long

    @Query("SELECT * FROM goal_contributions WHERE goal_id = :goalId ORDER BY epoch_day DESC, id DESC")
    fun observeContributions(goalId: Long): Flow<List<GoalContributionEntity>>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getById(id: Long): SavingsGoalEntity?

    @Upsert
    suspend fun upsert(goal: SavingsGoalEntity): Long

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert
    suspend fun insertContribution(contribution: GoalContributionEntity): Long

    @Query("SELECT * FROM goal_contributions WHERE id = :id")
    suspend fun getContribution(id: Long): GoalContributionEntity?

    @Query("DELETE FROM goal_contributions WHERE id = :id")
    suspend fun deleteContribution(id: Long)
}
