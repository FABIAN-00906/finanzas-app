package com.fabianmarin.finanzas.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fabianmarin.finanzas.di.AppEntryPoint
import com.fabianmarin.finanzas.domain.work.WorkCalendar
import com.fabianmarin.finanzas.domain.work.WorkReminderComposer
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** Cada tarde: pregunta por el sábado y recuerda registrar el pago el día que pagan. */
class WorkReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dependencies = AppEntryPoint.from(applicationContext)
        if (!dependencies.userPreferencesRepository().preferences.first().notificationsEnabled) return Result.success()
        val work = dependencies.workRepository()
        val profile = work.observeProfile().first() ?: return Result.success()

        val today = LocalDate.now()
        val paidWeek = WorkCalendar.weekPaidOn(today)
        val marks = work.observeMarks(paidWeek, WorkCalendar.weekStartOf(today).plusDays(6)).first()
        val reminders = WorkReminderComposer.compose(
            profile = profile,
            today = WorkCalendar.day(today, profile.settings, marks, today),
            paidWeek = WorkCalendar.week(paidWeek, profile.settings, marks, today),
            paidWeekIsPaid = work.observePayments(paidWeek, paidWeek).first().isNotEmpty(),
        )
        RendiNotifications.showWork(applicationContext, reminders)
        return Result.success()
    }
}
