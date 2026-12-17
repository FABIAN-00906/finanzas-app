package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.dao.SavingsGoalDao
import com.fabianmarin.finanzas.data.local.entity.GoalContributionEntity
import com.fabianmarin.finanzas.data.local.entity.SavingsGoalEntity
import com.fabianmarin.finanzas.domain.goals.GoalContribution
import com.fabianmarin.finanzas.domain.goals.SavingsGoal
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class SavingsGoalRepository @Inject constructor(private val dao: SavingsGoalDao) {

    fun observeGoals(): Flow<List<SavingsGoal>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    /** Total apartado en todas las metas. */
    fun observeTotalSaved(): Flow<Long> = dao.observeTotalSaved()

    fun observeContributions(goalId: Long): Flow<List<GoalContribution>> =
        dao.observeContributions(goalId).map { rows -> rows.map { it.toDomain() } }

    suspend fun save(id: Long?, name: String, iconKey: String, color: Long, targetCents: Long, deadline: LocalDate?) {
        require(targetCents > 0) { "La meta debe tener un valor" }
        val existing = id?.let { dao.getById(it) }
        dao.upsert(
            SavingsGoalEntity(
                id = existing?.id ?: 0,
                name = name.trim(),
                iconKey = iconKey,
                color = color,
                targetCents = targetCents,
                deadlineEpochDay = deadline?.toEpochDay(),
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            ),
        )
    }

    suspend fun delete(id: Long) = dao.deleteById(id)

    /** Aparta plata para la meta. */
    suspend fun deposit(goalId: Long, amountCents: Long, date: LocalDate, note: String = ""): Long {
        require(amountCents > 0) { "El abono debe ser mayor que cero" }
        return dao.insertContribution(
            GoalContributionEntity(goalId = goalId, amountCents = amountCents, epochDay = date.toEpochDay(), note = note.trim()),
        )
    }

    /** Saca plata de la meta. Devuelve false si se intenta sacar más de lo ahorrado. */
    suspend fun withdraw(goalId: Long, amountCents: Long, date: LocalDate, note: String = ""): Boolean {
        require(amountCents > 0) { "El retiro debe ser mayor que cero" }
        if (amountCents > dao.savedCents(goalId)) return false
        dao.insertContribution(
            GoalContributionEntity(goalId = goalId, amountCents = -amountCents, epochDay = date.toEpochDay(), note = note.trim()),
        )
        return true
    }

    /** Borra un abono o retiro. No deja borrar un abono si con eso lo ahorrado quedaría negativo. */
    suspend fun deleteContribution(id: Long): Boolean {
        val contribution = dao.getContribution(id) ?: return false
        if (dao.savedCents(contribution.goalId) - contribution.amountCents < 0) return false
        dao.deleteContribution(id)
        return true
    }
}
