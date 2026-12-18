package com.fabianmarin.finanzas.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.fabianmarin.finanzas.data.local.entity.DebtEntity
import com.fabianmarin.finanzas.data.local.entity.DebtPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.DebtRow
import kotlinx.coroutines.flow.Flow

@Dao
interface DebtDao {
    @Query(
        """
        SELECT d.id, d.person, d.direction, d.amount_cents, d.epoch_day, d.due_epoch_day, d.note,
               COALESCE(SUM(p.amount_cents), 0) AS paid_cents
        FROM debts d
        LEFT JOIN debt_payments p ON p.debt_id = d.id
        GROUP BY d.id
        """,
    )
    fun observeAll(): Flow<List<DebtRow>>

    @Query("SELECT * FROM debt_payments WHERE debt_id = :debtId ORDER BY epoch_day DESC, id DESC")
    fun observePayments(debtId: Long): Flow<List<DebtPaymentEntity>>

    @Query("SELECT COALESCE(SUM(amount_cents), 0) FROM debt_payments WHERE debt_id = :debtId")
    suspend fun paidCents(debtId: Long): Long

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun getById(id: Long): DebtEntity?

    @Upsert
    suspend fun upsert(debt: DebtEntity): Long

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Insert
    suspend fun insertPayment(payment: DebtPaymentEntity): Long

    @Insert
    suspend fun insertPayments(payments: List<DebtPaymentEntity>)

    @Query("SELECT * FROM debt_payments WHERE debt_id = :debtId")
    suspend fun payments(debtId: Long): List<DebtPaymentEntity>

    @Query("SELECT * FROM debt_payments WHERE id = :id")
    suspend fun getPayment(id: Long): DebtPaymentEntity?

    @Query("DELETE FROM debt_payments WHERE id = :id")
    suspend fun deletePayment(id: Long)
}
