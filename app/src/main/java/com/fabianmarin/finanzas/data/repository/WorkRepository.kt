package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.data.local.entity.WorkDayEntity
import com.fabianmarin.finanzas.data.local.entity.WorkProfileEntity
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.model.UndoAction
import com.fabianmarin.finanzas.domain.work.WorkPayment
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.util.weekRangeLabel
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Datos de "Mi trabajo": la tarifa, los días marcados a mano y los pagos de cada semana. */
@Singleton
class WorkRepository @Inject constructor(private val database: FinanzasDatabase, private val accountRepository: AccountRepository) {
    private val dao = database.workDao()
    private val transactionDao = database.transactionDao()

    /** null mientras no se haya configurado. */
    fun observeProfile(): Flow<WorkProfile?> = dao.observeProfile().map { it?.toDomain() }

    suspend fun saveProfile(profile: WorkProfile) {
        require(profile.settings.isConfigured) { "Falta la tarifa o los días de trabajo" }
        dao.upsertProfile(WorkProfileEntity.from(profile))
    }

    /** Días marcados a mano entre [from] y [to]: true si se trabajó, false si no. */
    fun observeMarks(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, Boolean>> = dao.observeDays(from.toEpochDay(), to.toEpochDay())
        .map { rows -> rows.associate { LocalDate.ofEpochDay(it.epochDay) to it.worked } }

    /** Guarda si se trabajó (o se va a trabajar) en [date]; null borra la marca y vuelve a lo que supone la app. */
    suspend fun setMark(date: LocalDate, worked: Boolean?) {
        if (worked == null) {
            dao.deleteDay(date.toEpochDay())
        } else {
            dao.upsertDay(WorkDayEntity(date.toEpochDay(), worked))
        }
    }

    /** Pagos de las semanas que empiezan entre [from] y [to]. */
    fun observePayments(from: LocalDate, to: LocalDate): Flow<List<WorkPayment>> =
        dao.observePayments(from.toEpochDay(), to.toEpochDay()).map { rows ->
            rows.map { WorkPayment(it.weekStart, it.transactionId, it.amountCents, it.paidOn) }
        }

    /**
     * Registra el pago de la semana como un ingreso y devuelve cómo deshacerlo,
     * o null si esa semana ya estaba pagada.
     */
    suspend fun registerPayment(weekStart: LocalDate, amountCents: Long, paidOn: LocalDate): UndoAction? {
        require(amountCents > 0) { "El pago debe ser mayor que cero" }
        if (dao.getPayment(weekStart.toEpochDay()) != null) return null
        val profile = dao.getProfile()
        val categoryId = profile?.categoryId ?: dao.defaultIncomeCategoryId()
        checkNotNull(categoryId) { "No hay categorías de ingreso" }
        val accountId = profile?.accountId ?: accountRepository.defaultAccountId()
        val income = TransactionEntity(
            amountCents = amountCents,
            type = TransactionType.INCOME,
            categoryId = categoryId,
            accountId = accountId,
            note = noteFor(weekStart),
            epochDay = paidOn.toEpochDay(),
        )
        val transactionId = dao.insertPaymentWithIncome(weekStart.toEpochDay(), income)
        // Al borrar el ingreso se borra también el pago de la semana (llave foránea en cascada).
        return UndoAction { transactionDao.deleteById(transactionId) }
    }

    /** Quita el pago de la semana borrando el ingreso que lo registró. */
    suspend fun removePayment(weekStart: LocalDate): UndoAction? {
        val payment = dao.getPayment(weekStart.toEpochDay()) ?: return null
        val income = transactionDao.getById(payment.transactionId) ?: return null
        transactionDao.deleteById(income.id)
        return UndoAction { transactionDao.restore(income, payment) }
    }

    companion object {
        /** Nota del ingreso, por ejemplo "Pago semana 14 – 20 dic". */
        fun noteFor(weekStart: LocalDate): String = "Pago semana ${weekStart.weekRangeLabel()}"
    }
}
