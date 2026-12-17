package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.dao.TransactionDao
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.util.epochDayRange
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TransactionRepository(private val dao: TransactionDao) {

    fun observeMonth(month: YearMonth): Flow<List<Transaction>> = observeRange(month, month)

    /** Movimientos entre el primer día de [from] y el último día de [to], ambos incluidos. */
    fun observeRange(from: YearMonth, to: YearMonth): Flow<List<Transaction>> =
        dao.observeBetween(from.epochDayRange().first, to.epochDayRange().last)
            .map { rows -> rows.map { it.toDomain() } }

    fun observeRecent(limit: Int = 5): Flow<List<Transaction>> =
        dao.observeRecent(limit).map { rows -> rows.map { it.toDomain() } }

    fun observeTotalsByCategory(type: TransactionType, month: YearMonth): Flow<List<CategoryTotal>> {
        val range = month.epochDayRange()
        return dao.observeTotalsByCategory(type, range.first, range.last).map { rows -> rows.map { it.toDomain() } }
    }

    /** Suma de los movimientos de un tipo entre dos fechas (ambas incluidas). */
    fun observeSum(type: TransactionType, from: LocalDate, to: LocalDate): Flow<Long> =
        dao.observeSum(type, from.toEpochDay(), to.toEpochDay())

    /** Plata disponible acumulada (ingresos menos gastos de todos los tiempos). */
    fun observeBalance(): Flow<Long> = dao.observeBalance()

    suspend fun getById(id: Long): TransactionEntity? = dao.getById(id)

    suspend fun save(
        id: Long?,
        amountCents: Long,
        type: TransactionType,
        categoryId: Long,
        note: String,
        date: LocalDate,
    ) {
        val existing = id?.let { dao.getById(it) }
        dao.upsert(
            TransactionEntity(
                id = existing?.id ?: 0,
                amountCents = amountCents,
                type = type,
                categoryId = categoryId,
                note = note.trim(),
                epochDay = date.toEpochDay(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            ),
        )
    }

    suspend fun delete(id: Long) = dao.deleteById(id)
}
