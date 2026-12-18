package com.fabianmarin.finanzas.data.repository

import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.local.entity.SpendingPlanEntity
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.data.local.entity.WorkDayEntity
import com.fabianmarin.finanzas.data.local.entity.WorkProfileEntity
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.model.UndoAction
import com.fabianmarin.finanzas.domain.work.DayMark
import com.fabianmarin.finanzas.domain.work.WorkCalendar
import com.fabianmarin.finanzas.domain.work.WorkPayment
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.util.weekRangeLabel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Datos de "Mi trabajo": la tarifa, los días marcados a mano y los pagos de cada semana. */
@Singleton
class WorkRepository @Inject constructor(
    private val database: FinanzasDatabase,
    private val accountRepository: AccountRepository,
    private val clock: Clock,
) {
    private val dao = database.workDao()
    private val transactionDao = database.transactionDao()

    /** null mientras no se haya configurado. */
    fun observeProfile(): Flow<WorkProfile?> = dao.observeProfile().map { it?.toDomain() }

    suspend fun saveProfile(profile: WorkProfile) {
        require(profile.settings.isConfigured) { "Falta la tarifa o los días de trabajo" }
        // La cuenta arranca el lunes de la semana en que se configuró y no se mueve al editar.
        val start = profile.settings.startDate
            ?: dao.getProfile()?.startEpochDay?.let(LocalDate::ofEpochDay)
            ?: WorkCalendar.weekStartOf(LocalDate.now(clock))
        dao.upsertProfile(WorkProfileEntity.from(profile.copy(settings = profile.settings.copy(startDate = start))))
    }

    /** Días marcados a mano entre [from] y [to]. */
    fun observeMarks(from: LocalDate, to: LocalDate): Flow<Map<LocalDate, DayMark>> = dao.observeDays(from.toEpochDay(), to.toEpochDay())
        .map { rows -> rows.associate { LocalDate.ofEpochDay(it.epochDay) to it.toDomain() } }

    /** Guarda lo que se dijo de [date]; null borra la marca y vuelve a lo que supone la app. */
    suspend fun setMark(date: LocalDate, mark: DayMark?) {
        if (mark == null) {
            dao.deleteDay(date.toEpochDay())
        } else {
            dao.upsertDay(WorkDayEntity.from(date, mark))
        }
    }

    /** Pagos de las semanas que empiezan entre [from] y [to]. */
    fun observePayments(from: LocalDate, to: LocalDate): Flow<List<WorkPayment>> =
        dao.observePayments(from.toEpochDay(), to.toEpochDay()).map { rows ->
            rows.map { WorkPayment(it.weekStart, it.transactionId, it.amountCents, it.paidOn, it.planId) }
        }

    /**
     * Registra el pago de la semana como un ingreso y devuelve cómo deshacerlo,
     * o null si esa semana ya estaba pagada. Si la configuración lo pide, crea además
     * un plan "que rinda" con esa plata desde [paidOn] hasta el día antes del siguiente pago.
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
        val plan = if (profile?.autoPlan == true) {
            SpendingPlanEntity(
                name = PLAN_NAME,
                amountCents = amountCents,
                startEpochDay = paidOn.toEpochDay(),
                endEpochDay = paidOn.plusDays(PLAN_DAYS - 1).toEpochDay(),
            )
        } else {
            null
        }
        val payment = dao.registerPayment(weekStart.toEpochDay(), income, plan)
        return UndoAction { dao.deletePayment(payment) }
    }

    /** Quita el pago de la semana: borra el ingreso que lo registró y el plan que se creó con él. */
    suspend fun removePayment(weekStart: LocalDate): UndoAction? {
        val payment = dao.getPayment(weekStart.toEpochDay()) ?: return null
        val income = transactionDao.getById(payment.transactionId) ?: return null
        val plan = payment.planId?.let { dao.getPlan(it) }
        dao.deletePayment(payment)
        return UndoAction { dao.restorePayment(payment, income, plan) }
    }

    companion object {
        /** Nota del ingreso, por ejemplo "Pago semana 14 – 20 dic". */
        fun noteFor(weekStart: LocalDate): String = "Pago semana ${weekStart.weekRangeLabel()}"

        /** Nombre del plan que se crea con cada pago. */
        const val PLAN_NAME = "Plata de la semana"

        /** El plan dura una semana: del día de pago al día antes del siguiente. */
        private const val PLAN_DAYS = 7L
    }
}
