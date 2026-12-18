package com.fabianmarin.finanzas.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

/** Programa los trabajos periódicos (recordatorios, copia automática y resumen semanal) con WorkManager: sobreviven a reinicios del celular. */
object ReminderScheduler {
    private const val WORK_NAME = "rendi-recordatorios-diarios"
    private const val WORK_REMINDERS_NAME = "rendi-recordatorios-trabajo"
    private const val AUTO_BACKUP_NAME = "rendi-copia-automatica"
    private const val WEEKLY_SUMMARY_NAME = "rendi-resumen-semanal"
    private val REMINDER_TIME: LocalTime = LocalTime.of(8, 0)

    /** Los avisos de "Mi trabajo" salen al final de la tarde, cuando ya se sabe si se trabajó. */
    val WORK_REMINDER_TIME: LocalTime = LocalTime.of(18, 0)

    /** La copia automática se guarda de madrugada, antes de que Android la suba a Google con el celular cargando. */
    val AUTO_BACKUP_TIME: LocalTime = LocalTime.of(1, 0)

    /** El resumen de la semana sale el domingo en la noche, cuando ya no hay más movimientos. */
    val WEEKLY_SUMMARY_DAY: DayOfWeek = DayOfWeek.SUNDAY
    val WEEKLY_SUMMARY_TIME: LocalTime = LocalTime.of(19, 0)

    fun schedule(context: Context) {
        val now = LocalDateTime.now()
        val workManager = WorkManager.getInstance(context)
        // KEEP: si ya está programado se respeta la hora original en lugar de reiniciar el ciclo.
        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.DAYS).setInitialDelay(delayUntilNextRun(now)).build(),
        )
        workManager.enqueueUniquePeriodicWork(
            WORK_REMINDERS_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WorkReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delayUntilNextRun(now, WORK_REMINDER_TIME))
                .build(),
        )
        workManager.enqueueUniquePeriodicWork(
            AUTO_BACKUP_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(delayUntilNextRun(now, AUTO_BACKUP_TIME))
                .build(),
        )
        workManager.enqueueUniquePeriodicWork(
            WEEKLY_SUMMARY_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<WeeklySummaryWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(delayUntilNextWeekly(now, WEEKLY_SUMMARY_DAY, WEEKLY_SUMMARY_TIME))
                .build(),
        )
    }

    /** Tiempo hasta la próxima vez que el reloj marque [time] (por defecto las 8:00 a. m.). */
    fun delayUntilNextRun(now: LocalDateTime, time: LocalTime = REMINDER_TIME): Duration {
        val todayRun = now.toLocalDate().atTime(time)
        val next = if (now.isBefore(todayRun)) todayRun else todayRun.plusDays(1)
        return Duration.between(now, next)
    }

    /** Tiempo hasta el próximo [day] a la hora [time] (si es hoy y ya pasó, el de la otra semana). */
    fun delayUntilNextWeekly(now: LocalDateTime, day: DayOfWeek, time: LocalTime): Duration {
        val thisWeek = now.toLocalDate().with(TemporalAdjusters.nextOrSame(day)).atTime(time)
        val next = if (now.isBefore(thisWeek)) thisWeek else thisWeek.plusWeeks(1)
        return Duration.between(now, next)
    }
}
