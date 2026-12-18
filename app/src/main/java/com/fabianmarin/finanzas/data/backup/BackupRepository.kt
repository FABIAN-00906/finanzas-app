package com.fabianmarin.finanzas.data.backup

import android.database.SQLException
import androidx.room.withTransaction
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** Exporta e importa todos los datos como JSON, y los movimientos como CSV para Excel. */
class BackupRepository(private val database: FinanzasDatabase, private val clock: () -> Long = System::currentTimeMillis) {
    private val dao = database.backupDao()

    suspend fun exportJson(): String = database.withTransaction {
        val backup = Backup(
            schemaVersion = FinanzasDatabase.VERSION,
            exportedAt = clock(),
            categories = dao.categories(),
            accounts = dao.accounts(),
            transactions = dao.transactions(),
            transfers = dao.transfers(),
            budgets = dao.budgets(),
            spendingPlans = dao.spendingPlans(),
            scheduledPayments = dao.scheduledPayments(),
            recurringTransactions = dao.recurringTransactions(),
            savingsGoals = dao.savingsGoals(),
            goalContributions = dao.goalContributions(),
            workProfile = dao.workProfile(),
            workDays = dao.workDays(),
            workPayments = dao.workPayments(),
            debts = dao.debts(),
            debtPayments = dao.debtPayments(),
        )
        BackupJson.encodeToString(Backup.serializer(), backup)
    }

    /** Reemplaza todos los datos por los de la copia. Si algo falla no se cambia nada. */
    suspend fun restoreJson(json: String): RestoreResult {
        val backup = try {
            BackupJson.decodeFromString(Backup.serializer(), json)
        } catch (_: SerializationException) {
            return RestoreResult.InvalidFile
        } catch (_: IllegalArgumentException) {
            return RestoreResult.InvalidFile
        }
        if (backup.app != Backup.APP_ID || !backup.hasConsistentReferences()) return RestoreResult.InvalidFile
        if (backup.schemaVersion > FinanzasDatabase.VERSION) return RestoreResult.NewerVersion

        try {
            replaceAll(backup)
        } catch (_: SQLException) {
            // Datos que la base rechaza (por ejemplo, un presupuesto repetido): la transacción se revierte.
            return RestoreResult.InvalidFile
        }
        return RestoreResult.Restored(backup.transactions.size)
    }

    private suspend fun replaceAll(backup: Backup) {
        database.withTransaction {
            // Primero las tablas hijas y luego las padres, por las llaves foráneas.
            dao.clearDebtPayments()
            dao.clearDebts()
            dao.clearWorkPayments()
            dao.clearWorkDays()
            dao.clearWorkProfile()
            dao.clearGoalContributions()
            dao.clearSavingsGoals()
            dao.clearRecurringTransactions()
            dao.clearScheduledPayments()
            dao.clearBudgets()
            dao.clearTransfers()
            dao.clearTransactions()
            dao.clearSpendingPlans()
            dao.clearAccounts()
            dao.clearCategories()

            dao.insertCategories(backup.categories)
            dao.insertAccounts(backup.accounts)
            dao.insertSpendingPlans(backup.spendingPlans)
            dao.insertTransactions(backup.transactions)
            dao.insertTransfers(backup.transfers)
            dao.insertBudgets(backup.budgets)
            dao.insertScheduledPayments(backup.scheduledPayments)
            dao.insertRecurringTransactions(backup.recurringTransactions)
            dao.insertSavingsGoals(backup.savingsGoals)
            dao.insertGoalContributions(backup.goalContributions)
            backup.workProfile?.let { dao.insertWorkProfile(it) }
            dao.insertWorkDays(backup.workDays)
            dao.insertWorkPayments(backup.workPayments)
            dao.insertDebts(backup.debts)
            dao.insertDebtPayments(backup.debtPayments)
        }
    }

    suspend fun exportCsv(): String = TransactionsCsv.build(dao.csvRows())

    private companion object {
        val BackupJson = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
        }
    }
}
