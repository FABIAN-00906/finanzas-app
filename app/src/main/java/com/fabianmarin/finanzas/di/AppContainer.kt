package com.fabianmarin.finanzas.di

import android.content.Context
import android.os.SystemClock
import com.fabianmarin.finanzas.data.backup.BackupRepository
import com.fabianmarin.finanzas.data.backup.DocumentFiles
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.preferences.UserPreferencesRepository
import com.fabianmarin.finanzas.data.preferences.UserPreferencesRepository.Companion.userPreferencesDataStore
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.BudgetRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.RecurringTransactionRepository
import com.fabianmarin.finanzas.data.repository.SavingsGoalRepository
import com.fabianmarin.finanzas.data.repository.ScheduledPaymentRepository
import com.fabianmarin.finanzas.data.repository.SpendingPlanRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.security.AppLock
import com.fabianmarin.finanzas.ui.undo.UndoManager
import com.fabianmarin.finanzas.widget.WidgetSummaryLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Contenedor de dependencias manual. Mantiene una única instancia de la base de datos
 * y de los repositorios durante toda la vida de la aplicación.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: FinanzasDatabase by lazy { FinanzasDatabase.build(appContext) }

    /** Trabajo que debe terminar aunque se cierre la pantalla que lo pidió. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val categoryRepository by lazy { CategoryRepository(database.categoryDao()) }
    val transactionRepository by lazy { TransactionRepository(database.transactionDao()) }
    val accountRepository by lazy { AccountRepository(database.accountDao()) }
    val budgetRepository by lazy { BudgetRepository(database.budgetDao()) }
    val spendingPlanRepository by lazy { SpendingPlanRepository(database.spendingPlanDao()) }
    val scheduledPaymentRepository by lazy {
        ScheduledPaymentRepository(database, transactionRepository, accountRepository)
    }
    val recurringTransactionRepository by lazy { RecurringTransactionRepository(database) }
    val savingsGoalRepository by lazy { SavingsGoalRepository(database.savingsGoalDao()) }
    val backupRepository by lazy { BackupRepository(database) }
    val documentFiles by lazy { DocumentFiles(appContext.contentResolver) }
    val userPreferencesRepository by lazy { UserPreferencesRepository(appContext.userPreferencesDataStore, applicationScope) }
    val undoManager by lazy { UndoManager(applicationScope) }
    val appLock by lazy { AppLock(clock = SystemClock::elapsedRealtime) }
    val widgetSummaryLoader by lazy { WidgetSummaryLoader(spendingPlanRepository, transactionRepository, accountRepository) }
}
