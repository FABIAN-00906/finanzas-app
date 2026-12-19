package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.dao.TransactionDao
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.model.UndoAction
import com.fabianmarin.finanzas.util.epochDayRange
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class TransactionRepository @Inject constructor(private val dao: TransactionDao) {

    fun observeMonth(month: YearMonth): Flow<List<Transaction>> = observeRange(month, month)

    /** Movimientos entre el primer día de [from] y el último día de [to], ambos incluidos. */
    fun observeRange(from: YearMonth, to: YearMonth): Flow<List<Transaction>> =
        dao.observeBetween(from.epochDayRange().first, to.epochDayRange().last)
            .map { rows -> rows.map { it.toDomain() } }

    fun observeRecent(limit: Int = 5): Flow<List<Transaction>> = dao.observeRecent(limit).map { rows -> rows.map { it.toDomain() } }

    fun observeTotalsByCategory(type: TransactionType, month: YearMonth): Flow<List<CategoryTotal>> {
        val range = month.epochDayRange()
        return dao.observeTotalsByCategory(type, range.first, range.last).map { rows -> rows.map { it.toDomain() } }
    }

    /** Suma de los movimientos de un tipo entre dos fechas (ambas incluidas). */
    fun observeSum(type: TransactionType, from: LocalDate, to: LocalDate): Flow<Long> =
        dao.observeSum(type, from.toEpochDay(), to.toEpochDay())

    /** Como [observeSum], pero solo los movimientos de pagos agendados y gastos fijos ([planned]) o solo los demás. */
    fun observeSum(type: TransactionType, from: LocalDate, to: LocalDate, planned: Boolean): Flow<Long> =
        dao.observeSum(type, from.toEpochDay(), to.toEpochDay(), planned)

    suspend fun getById(id: Long): TransactionEntity? = dao.getById(id)

    /**
     * Crea o actualiza un movimiento y devuelve su id. [planned] marca los gastos que salen de un pago
     * agendado o de un gasto fijo; al editar un movimiento se conserva lo que ya tenía.
     */
    suspend fun save(
        id: Long?,
        amountCents: Long,
        type: TransactionType,
        categoryId: Long,
        note: String,
        date: LocalDate,
        accountId: Long,
        planned: Boolean = false,
    ): Long {
        val existing = id?.let { dao.getById(it) }
        val rowId = dao.upsert(
            TransactionEntity(
                id = existing?.id ?: 0,
                amountCents = amountCents,
                type = type,
                categoryId = categoryId,
                accountId = accountId,
                note = note.trim(),
                epochDay = date.toEpochDay(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                planned = existing?.planned ?: planned,
            ),
        )
        // @Upsert devuelve -1 cuando actualiza, así que se usa el id que ya existía.
        return existing?.id ?: rowId
    }

    /** Borra el movimiento y devuelve cómo restaurarlo tal cual estaba, o null si no existía. */
    suspend fun delete(id: Long): UndoAction? {
        val deleted = dao.getById(id) ?: return null
        // Si era el pago de una semana de trabajo, el borrado en cascada también quita ese pago.
        val workPayment = dao.workPaymentFor(id)
        dao.deleteById(id)
        return UndoAction { dao.restore(deleted, workPayment) }
    }
}
