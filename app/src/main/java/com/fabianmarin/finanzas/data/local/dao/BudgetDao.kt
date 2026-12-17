package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.BudgetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE year_month = :yearMonth")
    fun observeForMonth(yearMonth: Int): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets WHERE year_month = :yearMonth")
    suspend fun getForMonth(yearMonth: Int): List<BudgetEntity>

    @Upsert
    suspend fun upsert(budget: BudgetEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnoringExisting(budgets: List<BudgetEntity>)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)
}
