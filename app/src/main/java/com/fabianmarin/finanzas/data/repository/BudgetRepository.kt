package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.dao.BudgetDao
import com.fabianmarin.finanzas.data.local.entity.BudgetEntity
import com.fabianmarin.finanzas.data.local.entity.toDomain
import com.fabianmarin.finanzas.domain.model.Budget
import com.fabianmarin.finanzas.util.toKey
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class BudgetRepository @Inject constructor(private val dao: BudgetDao) {

    fun observeMonth(month: YearMonth): Flow<List<Budget>> =
        dao.observeForMonth(month.toKey()).map { list -> list.map { it.toDomain() } }

    /** Crea o actualiza el presupuesto de una categoría para el mes indicado. */
    suspend fun setBudget(categoryId: Long, month: YearMonth, limitCents: Long) {
        val key = month.toKey()
        val existing = dao.getForMonth(key).firstOrNull { it.categoryId == categoryId }
        dao.upsert(
            BudgetEntity(id = existing?.id ?: 0, categoryId = categoryId, yearMonth = key, limitCents = limitCents),
        )
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    /**
     * Copia los presupuestos del mes anterior al mes indicado sin sobrescribir los que ya existan.
     * Devuelve cuántos presupuestos había en el mes anterior.
     */
    suspend fun copyFromPreviousMonth(month: YearMonth): Int {
        val previous = dao.getForMonth(month.minusMonths(1).toKey())
        dao.insertAllIgnoringExisting(previous.map { it.copy(id = 0, yearMonth = month.toKey()) })
        return previous.size
    }
}
