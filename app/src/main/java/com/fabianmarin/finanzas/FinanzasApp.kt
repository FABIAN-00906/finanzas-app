package com.fabianmarin.finanzas

import android.app.Application
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.RecurringTransactionRepository
import com.fabianmarin.finanzas.di.ApplicationScope
import com.fabianmarin.finanzas.notifications.BudgetAlertChecker
import com.fabianmarin.finanzas.notifications.ReminderScheduler
import com.fabianmarin.finanzas.notifications.RendiNotifications
import com.fabianmarin.finanzas.widget.WidgetSummaryLoader
import com.fabianmarin.finanzas.widget.WidgetUpdater
import com.fabianmarin.finanzas.widget.WorkWidgetLoader
import dagger.hilt.android.HiltAndroidApp
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Punto de entrada: precarga las categorías y la cuenta principal, registra los movimientos fijos y programa los recordatorios. */
@HiltAndroidApp
class FinanzasApp : Application() {

    @Inject lateinit var categoryRepository: CategoryRepository

    @Inject lateinit var accountRepository: AccountRepository

    @Inject lateinit var recurringTransactionRepository: RecurringTransactionRepository

    @Inject lateinit var widgetSummaryLoader: WidgetSummaryLoader

    @Inject lateinit var budgetAlertChecker: BudgetAlertChecker

    @Inject lateinit var workWidgetLoader: WorkWidgetLoader

    @Inject @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            categoryRepository.ensureDefaults()
            accountRepository.ensureDefault()
            recurringTransactionRepository.applyDue(LocalDate.now())
        }
        WidgetUpdater.start(this, widgetSummaryLoader, workWidgetLoader, applicationScope)
        RendiNotifications.createChannels(this)
        budgetAlertChecker.watch(applicationScope)
        ReminderScheduler.schedule(this)
    }
}
