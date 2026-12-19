package com.fabianmarin.finanzas.data.repository

import androidx.room.withTransaction
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.local.entity.RecurringTransactionEntity
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.recurring.RecurringScheduler
import com.fabianmarin.finanzas.domain.recurring.RecurringTransaction
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RecurringTransactionRepository @Inject constructor(private val database: FinanzasDatabase) {
    private val dao = database.recurringTransactionDao()
    private val transactionDao = database.transactionDao()

    fun observeAll(): Flow<List<RecurringTransaction>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    @Suppress("LongParameterList")
    suspend fun save(
        id: Long?,
        name: String,
        amountCents: Long,
        type: TransactionType,
        categoryId: Long,
        accountId: Long,
        recurrence: Recurrence,
        startDate: LocalDate,
    ) {
        require(recurrence != Recurrence.NONE) { "Un movimiento fijo debe repetirse" }
        val existing = id?.let { dao.getById(it) }
        dao.upsert(
            RecurringTransactionEntity(
                id = existing?.id ?: 0,
                name = name.trim(),
                amountCents = amountCents,
                type = type,
                categoryId = categoryId,
                accountId = accountId,
                recurrence = recurrence,
                anchorDay = startDate.dayOfMonth,
                nextEpochDay = startDate.toEpochDay(),
                active = existing?.active ?: true,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            ),
        )
    }

    suspend fun setActive(id: Long, active: Boolean) = dao.setActive(id, active)

    suspend fun delete(id: Long) = dao.deleteById(id)

    /**
     * Registra los movimientos fijos cuya fecha ya llegó y los deja programados para la siguiente.
     * Devuelve cuántos movimientos se registraron.
     */
    suspend fun applyDue(today: LocalDate): Int = database.withTransaction {
        var registered = 0
        dao.getDue(today.toEpochDay()).forEach { rule ->
            val catchUp = RecurringScheduler.catchUp(LocalDate.ofEpochDay(rule.nextEpochDay), rule.recurrence, rule.anchorDay, today)
            catchUp.dueDates.forEach { date ->
                transactionDao.upsert(
                    TransactionEntity(
                        amountCents = rule.amountCents,
                        type = rule.type,
                        categoryId = rule.categoryId,
                        accountId = rule.accountId,
                        note = rule.name,
                        epochDay = date.toEpochDay(),
                        planned = rule.type == TransactionType.EXPENSE,
                    ),
                )
            }
            dao.setNext(rule.id, catchUp.nextDate.toEpochDay())
            registered += catchUp.dueDates.size
        }
        registered
    }
}
