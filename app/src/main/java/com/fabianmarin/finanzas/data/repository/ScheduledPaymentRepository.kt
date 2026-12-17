package com.fabianmarin.finanzas.data.repository

import androidx.room.withTransaction
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.local.entity.ScheduledPaymentEntity
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.model.UndoAction
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class ScheduledPaymentRepository @Inject constructor(
    private val database: FinanzasDatabase,
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
) {
    private val dao = database.scheduledPaymentDao()

    fun observePending(): Flow<List<ScheduledPayment>> =
        dao.observePending().map { rows -> rows.map { it.toDomain() } }

    suspend fun getPendingUntil(date: LocalDate): List<ScheduledPayment> =
        dao.getPendingUntil(date.toEpochDay()).map { it.toDomain() }

    suspend fun save(
        id: Long?,
        name: String,
        amountCents: Long,
        categoryId: Long,
        dueDate: LocalDate,
        recurrence: Recurrence,
    ) {
        val existing = id?.let { dao.getById(it) }
        dao.upsert(
            ScheduledPaymentEntity(
                id = existing?.id ?: 0,
                name = name.trim(),
                amountCents = amountCents,
                categoryId = categoryId,
                dueEpochDay = dueDate.toEpochDay(),
                recurrence = recurrence,
                anchorDay = dueDate.dayOfMonth,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            ),
        )
    }

    /**
     * Marca como pagada la fecha pendiente del pago y, si se pide, lo registra como gasto de hoy.
     * Los pagos recurrentes pasan a su siguiente fecha; los de una vez quedan pagados.
     * Devuelve cómo deshacerlo: vuelve a la fecha anterior y borra el gasto registrado.
     */
    suspend fun markPaid(payment: ScheduledPayment, registerExpense: Boolean, today: LocalDate): UndoAction? = database.withTransaction {
        val entity = dao.getById(payment.id) ?: return@withTransaction null
        val expenseId = if (registerExpense) {
            transactionRepository.save(
                id = null,
                amountCents = payment.amountCents,
                type = TransactionType.EXPENSE,
                categoryId = payment.category.id,
                note = payment.name,
                date = today,
                accountId = accountRepository.defaultAccountId(),
            )
        } else {
            null
        }
        // Se parte de la fecha guardada para no avanzar dos veces si la pantalla estaba desactualizada.
        val next = payment.copy(dueDate = LocalDate.ofEpochDay(entity.dueEpochDay)).nextDueDate()
        dao.upsert(
            if (next == null) entity.copy(paid = true) else entity.copy(dueEpochDay = next.toEpochDay()),
        )
        UndoAction {
            database.withTransaction {
                dao.upsert(entity)
                expenseId?.let { transactionRepository.delete(it) }
            }
        }
    }

    suspend fun delete(id: Long) = dao.deleteById(id)
}
