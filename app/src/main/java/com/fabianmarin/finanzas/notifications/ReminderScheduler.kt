package com.fabianmarin.finanzas.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit

/** Programa la revisión diaria de recordatorios con WorkManager (sobrevive a reinicios del celular). */
object ReminderScheduler {
    private const val WORK_NAME = "rendi-recordatorios-diarios"
    private val REMINDER_TIME: LocalTime = LocalTime.of(8, 0)

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(delayUntilNextRun(LocalDateTime.now()))
            .build()
        // KEEP: si ya está programado se respeta la hora original en lugar de reiniciar el ciclo.
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Tiempo hasta las 8:00 a. m. siguientes. */
    fun delayUntilNextRun(now: LocalDateTime): Duration {
        val todayRun = now.toLocalDate().atTime(REMINDER_TIME)
        val next = if (now.isBefore(todayRun)) todayRun else todayRun.plusDays(1)
        return Duration.between(now, next)
    }
}
