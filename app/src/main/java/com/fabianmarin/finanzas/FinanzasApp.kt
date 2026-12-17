package com.fabianmarin.finanzas

import android.app.Application
import com.fabianmarin.finanzas.di.AppContainer
import com.fabianmarin.finanzas.notifications.ReminderScheduler
import com.fabianmarin.finanzas.notifications.RendiNotifications
import com.fabianmarin.finanzas.widget.WidgetUpdater
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Punto de entrada: crea el contenedor de dependencias, precarga las categorías y programa los recordatorios. */
class FinanzasApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.applicationScope.launch {
            container.categoryRepository.ensureDefaults()
            container.accountRepository.ensureDefault()
            container.recurringTransactionRepository.applyDue(LocalDate.now())
        }
        WidgetUpdater.start(this, container.widgetSummaryLoader, container.applicationScope)
        RendiNotifications.createChannels(this)
        ReminderScheduler.schedule(this)
    }
}
