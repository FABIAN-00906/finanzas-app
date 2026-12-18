package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.GoalContributionEntity
import com.fabianmarin.finanzas.data.local.entity.SpendingPlanEntity
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.data.local.entity.WorkDayEntity
import com.fabianmarin.finanzas.data.local.entity.WorkPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.WorkPaymentRow
import com.fabianmarin.finanzas.data.local.entity.WorkProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkDao {
    @Query("SELECT * FROM work_profile WHERE id = ${WorkProfileEntity.SINGLE_ID}")
    fun observeProfile(): Flow<WorkProfileEntity?>

    @Query("SELECT * FROM work_profile WHERE id = ${WorkProfileEntity.SINGLE_ID}")
    suspend fun getProfile(): WorkProfileEntity?

    @Upsert
    suspend fun upsertProfile(profile: WorkProfileEntity)

    @Query("SELECT * FROM work_days WHERE epoch_day BETWEEN :startEpochDay AND :endEpochDay")
    fun observeDays(startEpochDay: Long, endEpochDay: Long): Flow<List<WorkDayEntity>>

    @Upsert
    suspend fun upsertDay(day: WorkDayEntity)

    @Query("DELETE FROM work_days WHERE epoch_day = :epochDay")
    suspend fun deleteDay(epochDay: Long)

    @Query(
        """
        SELECT p.week_start_epoch_day, p.transaction_id, p.plan_id, p.contribution_id, t.amount_cents, t.epoch_day,
            c.amount_cents AS saved_cents
        FROM work_payments p
        INNER JOIN transactions t ON t.id = p.transaction_id
        LEFT JOIN goal_contributions c ON c.id = p.contribution_id
        WHERE p.week_start_epoch_day BETWEEN :startEpochDay AND :endEpochDay
        ORDER BY p.week_start_epoch_day
        """,
    )
    fun observePayments(startEpochDay: Long, endEpochDay: Long): Flow<List<WorkPaymentRow>>

    @Query("SELECT * FROM work_payments WHERE week_start_epoch_day = :weekStartEpochDay")
    suspend fun getPayment(weekStartEpochDay: Long): WorkPaymentEntity?

    /** Categoría de ingreso para el pago si no se eligió una: "Salario" o la primera visible. */
    @Query(
        """
        SELECT id FROM categories
        WHERE type = 'INCOME' AND hidden = 0
        ORDER BY (name = 'Salario') DESC, id
        LIMIT 1
        """,
    )
    suspend fun defaultIncomeCategoryId(): Long?

    @Insert
    suspend fun insertTransaction(transaction: TransactionEntity): Long

    @Upsert
    suspend fun upsertTransaction(transaction: TransactionEntity)

    @Insert
    suspend fun insertPayment(payment: WorkPaymentEntity)

    @Insert
    suspend fun insertPlan(plan: SpendingPlanEntity): Long

    @Upsert
    suspend fun upsertPlan(plan: SpendingPlanEntity)

    @Query("SELECT * FROM spending_plans WHERE id = :id")
    suspend fun getPlan(id: Long): SpendingPlanEntity?

    @Query("DELETE FROM spending_plans WHERE id = :id")
    suspend fun deletePlan(id: Long)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransaction(id: Long)

    @Insert
    suspend fun insertContribution(contribution: GoalContributionEntity): Long

    @Upsert
    suspend fun upsertContribution(contribution: GoalContributionEntity)

    @Query("SELECT * FROM goal_contributions WHERE id = :id")
    suspend fun getContribution(id: Long): GoalContributionEntity?

    @Query("DELETE FROM goal_contributions WHERE id = :id")
    suspend fun deleteContribution(id: Long)

    /** La meta existe todavía (si se borró, el pago no aparta nada). */
    @Query("SELECT EXISTS(SELECT 1 FROM savings_goals WHERE id = :id)")
    suspend fun goalExists(id: Long): Boolean

    /** Registra el ingreso (y el plan, si se pide) y los liga a la semana, todo o nada. */
    @Transaction
    suspend fun registerPayment(
        weekStartEpochDay: Long,
        income: TransactionEntity,
        plan: SpendingPlanEntity?,
        saving: GoalContributionEntity?,
    ): WorkPaymentEntity {
        val payment = WorkPaymentEntity(
            weekStartEpochDay = weekStartEpochDay,
            transactionId = insertTransaction(income),
            planId = plan?.let { insertPlan(it) },
            contributionId = saving?.let { insertContribution(it) },
        )
        insertPayment(payment)
        return payment
    }

    /** Borra el ingreso del pago (el pago se va en cascada), el plan y el abono a la meta que se crearon con él. */
    @Transaction
    suspend fun deletePayment(payment: WorkPaymentEntity) {
        deleteTransaction(payment.transactionId)
        payment.planId?.let { deletePlan(it) }
        payment.contributionId?.let { deleteContribution(it) }
    }

    /** Vuelve a poner un pago borrado tal cual estaba: plan, ingreso y la semana pagada. */
    @Transaction
    suspend fun restorePayment(
        payment: WorkPaymentEntity,
        income: TransactionEntity,
        plan: SpendingPlanEntity?,
        saving: GoalContributionEntity?,
    ) {
        plan?.let { upsertPlan(it) }
        saving?.let { upsertContribution(it) }
        upsertTransaction(income)
        insertPayment(payment)
    }
}
