package com.fabianmarin.finanzas.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fabianmarin.finanzas.di.AppEntryPoint
import java.io.IOException

/** Cada madrugada guarda la copia automática que Android sube a Google. */
class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = try {
        AppEntryPoint.from(applicationContext).autoBackup().save()
        Result.success()
    } catch (_: IOException) {
        Result.retry()
    }
}
