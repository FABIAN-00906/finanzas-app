package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.fabianmarin.finanzas.data.local.entity.AccountEntity
import com.fabianmarin.finanzas.data.local.entity.BudgetEntity
import com.fabianmarin.finanzas.data.local.entity.CategoryEntity
import com.fabianmarin.finanzas.data.local.entity.CsvTransactionRow
import com.fabianmarin.finanzas.data.local.entity.DebtEntity
import com.fabianmarin.finanzas.data.local.entity.DebtPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.GoalContributionEntity
import com.fabianmarin.finanzas.data.local.entity.RecurringTransactionEntity
import com.fabianmarin.finanzas.data.local.entity.SavingsGoalEntity
import com.fabianmarin.finanzas.data.local.entity.ScheduledPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.SpendingPlanEntity
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.data.local.entity.TransferEntity
import com.fabianmarin.finanzas.data.local.entity.WorkDayEntity
import com.fabianmarin.finanzas.data.local.entity.WorkPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.WorkProfileEntity

/** Lectura y escritura de todas las tablas para la copia de seguridad. */
@Dao
interface BackupDao {
    @Query("SELECT * FROM categories ORDER BY id")
    suspend fun categories(): List<CategoryEntity>

    @Query("SELECT * FROM accounts ORDER BY id")
    suspend fun accounts(): List<AccountEntity>

    @Query("SELECT * FROM transactions ORDER BY id")
    suspend fun transactions(): List<TransactionEntity>

    @Query("SELECT * FROM transfers ORDER BY id")
    suspend fun transfers(): List<TransferEntity>

    @Query("SELECT * FROM budgets ORDER BY id")
    suspend fun budgets(): List<BudgetEntity>

    @Query("SELECT * FROM spending_plans ORDER BY id")
    suspend fun spendingPlans(): List<SpendingPlanEntity>

    @Query("SELECT * FROM scheduled_payments ORDER BY id")
    suspend fun scheduledPayments(): List<ScheduledPaymentEntity>

    @Query("SELECT * FROM recurring_transactions ORDER BY id")
    suspend fun recurringTransactions(): List<RecurringTransactionEntity>

    @Query("SELECT * FROM savings_goals ORDER BY id")
    suspend fun savingsGoals(): List<SavingsGoalEntity>

    @Query("SELECT * FROM goal_contributions ORDER BY id")
    suspend fun goalContributions(): List<GoalContributionEntity>

    @Query("SELECT * FROM work_profile LIMIT 1")
    suspend fun workProfile(): WorkProfileEntity?

    @Query("SELECT * FROM work_days ORDER BY epoch_day")
    suspend fun workDays(): List<WorkDayEntity>

    @Query("SELECT * FROM work_payments ORDER BY week_start_epoch_day")
    suspend fun workPayments(): List<WorkPaymentEntity>

    @Query("SELECT * FROM debts ORDER BY id")
    suspend fun debts(): List<DebtEntity>

    @Query("SELECT * FROM debt_payments ORDER BY id")
    suspend fun debtPayments(): List<DebtPaymentEntity>

    @Insert
    suspend fun insertDebts(items: List<DebtEntity>)

    @Insert
    suspend fun insertDebtPayments(items: List<DebtPaymentEntity>)

    @Query("DELETE FROM debt_payments")
    suspend fun clearDebtPayments()

    @Query("DELETE FROM debts")
    suspend fun clearDebts()

    @Insert
    suspend fun insertCategories(items: List<CategoryEntity>)

    @Insert
    suspend fun insertAccounts(items: List<AccountEntity>)

    @Insert
    suspend fun insertTransactions(items: List<TransactionEntity>)

    @Insert
    suspend fun insertTransfers(items: List<TransferEntity>)

    @Insert
    suspend fun insertBudgets(items: List<BudgetEntity>)

    @Insert
    suspend fun insertSpendingPlans(items: List<SpendingPlanEntity>)

    @Insert
    suspend fun insertScheduledPayments(items: List<ScheduledPaymentEntity>)

    @Insert
    suspend fun insertRecurringTransactions(items: List<RecurringTransactionEntity>)

    @Insert
    suspend fun insertSavingsGoals(items: List<SavingsGoalEntity>)

    @Insert
    suspend fun insertGoalContributions(items: List<GoalContributionEntity>)

    @Insert
    suspend fun insertWorkProfile(item: WorkProfileEntity)

    @Insert
    suspend fun insertWorkDays(items: List<WorkDayEntity>)

    @Insert
    suspend fun insertWorkPayments(items: List<WorkPaymentEntity>)

    @Query("DELETE FROM work_payments")
    suspend fun clearWorkPayments()

    @Query("DELETE FROM work_days")
    suspend fun clearWorkDays()

    @Query("DELETE FROM work_profile")
    suspend fun clearWorkProfile()

    @Query("DELETE FROM goal_contributions")
    suspend fun clearGoalContributions()

    @Query("DELETE FROM savings_goals")
    suspend fun clearSavingsGoals()

    @Query("DELETE FROM recurring_transactions")
    suspend fun clearRecurringTransactions()

    @Query("DELETE FROM scheduled_payments")
    suspend fun clearScheduledPayments()

    @Query("DELETE FROM budgets")
    suspend fun clearBudgets()

    @Query("DELETE FROM transfers")
    suspend fun clearTransfers()

    @Query("DELETE FROM transactions")
    suspend fun clearTransactions()

    @Query("DELETE FROM spending_plans")
    suspend fun clearSpendingPlans()

    @Query("DELETE FROM accounts")
    suspend fun clearAccounts()

    @Query("DELETE FROM categories")
    suspend fun clearCategories()

    /** Movimientos con nombres legibles para exportar a hojas de cálculo. */
    @Query(
        """
        SELECT t.epoch_day, t.type, t.amount_cents, t.note,
               c.name AS category_name, a.name AS account_name
        FROM transactions t
        INNER JOIN categories c ON c.id = t.category_id
        INNER JOIN accounts a ON a.id = t.account_id
        ORDER BY t.epoch_day, t.id
        """,
    )
    suspend fun csvRows(): List<CsvTransactionRow>
}
