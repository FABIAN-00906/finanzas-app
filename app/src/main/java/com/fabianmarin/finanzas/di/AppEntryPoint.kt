package com.fabianmarin.finanzas.di

import android.content.Context
import com.fabianmarin.finanzas.data.backup.AutoBackup
import com.fabianmarin.finanzas.data.preferences.UserPreferencesRepository
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.DebtRepository
import com.fabianmarin.finanzas.data.repository.RecurringTransactionRepository
import com.fabianmarin.finanzas.data.repository.ScheduledPaymentRepository
import com.fabianmarin.finanzas.data.repository.SpendingPlanRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.data.repository.WorkRepository
import com.fabianmarin.finanzas.notifications.BudgetAlertChecker
import com.fabianmarin.finanzas.widget.WidgetSummaryLoader
import com.fabianmarin.finanzas.widget.WorkWidgetLoader
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope

/**
 * Acceso a las dependencias desde clases que crea el sistema y Hilt no puede construir:
 * los workers de recordatorios, el receptor de las notificaciones y el widget de Glance.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppEntryPoint {
    fun userPreferencesRepository(): UserPreferencesRepository
    fun transactionRepository(): TransactionRepository
    fun accountRepository(): AccountRepository
    fun scheduledPaymentRepository(): ScheduledPaymentRepository
    fun spendingPlanRepository(): SpendingPlanRepository
    fun recurringTransactionRepository(): RecurringTransactionRepository
    fun widgetSummaryLoader(): WidgetSummaryLoader
    fun workWidgetLoader(): WorkWidgetLoader
    fun workRepository(): WorkRepository
    fun autoBackup(): AutoBackup
    fun debtRepository(): DebtRepository
    fun budgetAlertChecker(): BudgetAlertChecker

    @ApplicationScope
    fun applicationScope(): CoroutineScope

    companion object {
        fun from(context: Context): AppEntryPoint = EntryPointAccessors.fromApplication(context, AppEntryPoint::class.java)
    }
}
