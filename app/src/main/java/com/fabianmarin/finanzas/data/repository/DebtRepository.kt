package com.fabianmarin.finanzas.data.repository

import androidx.room.withTransaction
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.local.entity.DebtEntity
import com.fabianmarin.finanzas.data.local.entity.DebtPaymentEntity
import com.fabianmarin.finanzas.domain.debts.Debt
import com.fabianmarin.finanzas.domain.debts.DebtDirection
import com.fabianmarin.finanzas.domain.debts.DebtPayment
import com.fabianmarin.finanzas.domain.model.UndoAction
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Plata que me deben y que debo, con sus abonos. */
@Singleton
class DebtRepository @Inject constructor(private val database: FinanzasDatabase) {
    private val dao = database.debtDao()

    fun observeDebts(): Flow<List<Debt>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    fun observePayments(debtId: Long): Flow<List<DebtPayment>> = dao.observePayments(debtId).map { rows -> rows.map { it.toDomain() } }

    @Suppress("LongParameterList")
    suspend fun save(
        id: Long?,
        person: String,
        direction: DebtDirection,
        amountCents: Long,
        date: LocalDate,
        dueDate: LocalDate?,
        note: String,
    ): Long {
        require(amountCents > 0) { "La deuda debe tener un valor" }
        require(person.isNotBlank()) { "Falta la persona" }
        val existing = id?.let { dao.getById(it) }
        val rowId = dao.upsert(
            DebtEntity(
                id = existing?.id ?: 0,
                person = person.trim(),
                direction = direction,
                amountCents = amountCents,
                epochDay = date.toEpochDay(),
                dueEpochDay = dueDate?.toEpochDay(),
                note = note.trim(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            ),
        )
        return existing?.id ?: rowId
    }

    /** Borra la deuda con sus abonos y devuelve cómo deshacerlo. */
    suspend fun delete(id: Long): UndoAction? {
        val debt = dao.getById(id) ?: return null
        val payments = dao.payments(id)
        dao.deleteById(id)
        return UndoAction {
            database.withTransaction {
                dao.upsert(debt)
                dao.insertPayments(payments)
            }
        }
    }

    /** Registra un abono. Devuelve false si pasa de lo que falta por pagar. */
    suspend fun addPayment(debtId: Long, amountCents: Long, date: LocalDate, note: String = ""): Boolean {
        val debt = dao.getById(debtId) ?: return false
        if (amountCents <= 0 || amountCents > debt.amountCents - dao.paidCents(debtId)) return false
        dao.insertPayment(DebtPaymentEntity(debtId = debtId, amountCents = amountCents, epochDay = date.toEpochDay(), note = note.trim()))
        return true
    }

    /** Salda la deuda abonando todo lo que falta. */
    suspend fun settle(debtId: Long, date: LocalDate): UndoAction? {
        val debt = dao.getById(debtId) ?: return null
        val remaining = debt.amountCents - dao.paidCents(debtId)
        if (remaining <= 0) return null
        val paymentId = dao.insertPayment(
            DebtPaymentEntity(debtId = debtId, amountCents = remaining, epochDay = date.toEpochDay(), note = "Saldada"),
        )
        return UndoAction { dao.deletePayment(paymentId) }
    }

    suspend fun deletePayment(id: Long): UndoAction? {
        val payment = dao.getPayment(id) ?: return null
        dao.deletePayment(id)
        return UndoAction { dao.insertPayment(payment) }
    }
}
