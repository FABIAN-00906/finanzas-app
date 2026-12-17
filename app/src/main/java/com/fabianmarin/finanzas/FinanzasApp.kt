package com.fabianmarin.finanzas

import android.app.Application
import com.fabianmarin.finanzas.di.AppContainer
import com.fabianmarin.finanzas.notifications.ReminderScheduler
import com.fabianmarin.finanzas.notifications.RendiNotifications
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Punto de entrada: crea el contenedor de dependencias, precarga las categorías y programa los recordatorios. */
class FinanzasApp : Application() {

    lateinit var container: AppContainer
        private set

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        applicationScope.launch {
            container.categoryRepository.ensureDefaults()
            container.accountRepository.ensureDefault()
            container.recurringTransactionRepository.applyDue(LocalDate.now())
        }
        RendiNotifications.createChannels(this)
        ReminderScheduler.schedule(this)
    }
}
