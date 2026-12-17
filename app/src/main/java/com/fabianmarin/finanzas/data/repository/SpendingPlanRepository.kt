package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.dao.SpendingPlanDao
import com.fabianmarin.finanzas.data.local.entity.SpendingPlanEntity
import com.fabianmarin.finanzas.data.local.entity.toDomain
import com.fabianmarin.finanzas.domain.model.SpendingPlan
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class SpendingPlanRepository @Inject constructor(private val dao: SpendingPlanDao) {

    fun observeActive(today: LocalDate): Flow<SpendingPlan?> =
        dao.observeActive(today.toEpochDay()).map { it?.toDomain() }

    suspend fun save(id: Long?, name: String, amountCents: Long, startDate: LocalDate, endDate: LocalDate) {
        val existing = id?.let { dao.getById(it) }
        dao.upsert(
            SpendingPlanEntity(
                id = existing?.id ?: 0,
                name = name.trim(),
                amountCents = amountCents,
                startEpochDay = startDate.toEpochDay(),
                endEpochDay = endDate.toEpochDay(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            ),
        )
    }

    suspend fun delete(id: Long) = dao.deleteById(id)
}
