package com.fabianmarin.finanzas.di

import android.content.ContentResolver
import android.content.Context
import android.os.SystemClock
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.fabianmarin.finanzas.data.backup.AutoBackup
import com.fabianmarin.finanzas.data.backup.BackupRepository
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.local.dao.AccountDao
import com.fabianmarin.finanzas.data.local.dao.BudgetDao
import com.fabianmarin.finanzas.data.local.dao.CategoryDao
import com.fabianmarin.finanzas.data.local.dao.SavingsGoalDao
import com.fabianmarin.finanzas.data.local.dao.SpendingPlanDao
import com.fabianmarin.finanzas.data.local.dao.TransactionDao
import com.fabianmarin.finanzas.data.preferences.UserPreferencesRepository
import com.fabianmarin.finanzas.data.preferences.UserPreferencesRepository.Companion.userPreferencesDataStore
import com.fabianmarin.finanzas.domain.security.AppLock
import com.fabianmarin.finanzas.ui.undo.UndoManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import java.time.Clock
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Lo que Hilt no puede construir solo: la base de datos y sus DAO, DataStore y las clases
 * sin anotaciones que reciben un reloj o un scope. El resto usa @Inject en su constructor.
 */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Reloj del sistema; en pruebas se puede cambiar por uno fijo. */
    @Provides
    fun provideClock(): Clock = Clock.systemDefaultZone()

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FinanzasDatabase = FinanzasDatabase.build(context)

    @Provides
    fun provideCategoryDao(database: FinanzasDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideTransactionDao(database: FinanzasDatabase): TransactionDao = database.transactionDao()

    @Provides
    fun provideBudgetDao(database: FinanzasDatabase): BudgetDao = database.budgetDao()

    @Provides
    fun provideSpendingPlanDao(database: FinanzasDatabase): SpendingPlanDao = database.spendingPlanDao()

    @Provides
    fun provideAccountDao(database: FinanzasDatabase): AccountDao = database.accountDao()

    @Provides
    fun provideSavingsGoalDao(database: FinanzasDatabase): SavingsGoalDao = database.savingsGoalDao()

    @Provides
    fun provideContentResolver(@ApplicationContext context: Context): ContentResolver = context.contentResolver

    @Provides
    @Singleton
    fun provideBackupRepository(database: FinanzasDatabase): BackupRepository = BackupRepository(database)

    @Provides
    @Singleton
    fun provideAutoBackup(@ApplicationContext context: Context, repository: BackupRepository): AutoBackup =
        AutoBackup(File(context.filesDir, AutoBackup.FOLDER), repository)

    @Provides
    fun provideUserPreferencesDataStore(@ApplicationContext context: Context): DataStore<Preferences> = context.userPreferencesDataStore

    @Provides
    @Singleton
    fun provideUserPreferencesRepository(
        dataStore: DataStore<Preferences>,
        @ApplicationScope scope: CoroutineScope,
    ): UserPreferencesRepository = UserPreferencesRepository(dataStore, scope)

    @Provides
    @Singleton
    fun provideUndoManager(@ApplicationScope scope: CoroutineScope): UndoManager = UndoManager(scope)

    @Provides
    @Singleton
    fun provideAppLock(): AppLock = AppLock(clock = SystemClock::elapsedRealtime)
}
