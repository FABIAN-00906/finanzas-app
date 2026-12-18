package com.fabianmarin.finanzas.data.backup

import com.fabianmarin.finanzas.data.local.entity.AccountEntity
import com.fabianmarin.finanzas.data.local.entity.BudgetEntity
import com.fabianmarin.finanzas.data.local.entity.CategoryEntity
import com.fabianmarin.finanzas.data.local.entity.DebtEntity
import com.fabianmarin.finanzas.data.local.entity.DebtPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.GoalContributionEntity
import com.fabianmarin.finanzas.data.local.entity.RecurringTransactionEntity
import com.fabianmarin.finanzas.data.local.entity.SavingsGoalEntity
import com.fabianmarin.finanzas.data.local.entity.ScheduledPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.SpendingPlanEntity
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.data.local.entity.TransferEntity
import com.fabianmarin.finanzas.data.local.entity.WorkDayEntity
import com.fabianmarin.finanzas.data.local.entity.WorkPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.WorkProfileEntity
import kotlinx.serialization.Serializable

/**
 * Copia completa de los datos. Refleja las tablas de la versión [schemaVersion] de la base de datos;
 * si en el futuro cambia una tabla, la restauración debe adaptar las copias viejas antes de insertarlas.
 */
@Serializable
data class Backup(
    val app: String = APP_ID,
    val schemaVersion: Int,
    val exportedAt: Long,
    val categories: List<CategoryEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val transfers: List<TransferEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val spendingPlans: List<SpendingPlanEntity> = emptyList(),
    val scheduledPayments: List<ScheduledPaymentEntity> = emptyList(),
    val recurringTransactions: List<RecurringTransactionEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList(),
    val goalContributions: List<GoalContributionEntity> = emptyList(),
    val workProfile: WorkProfileEntity? = null,
    val workDays: List<WorkDayEntity> = emptyList(),
    val workPayments: List<WorkPaymentEntity> = emptyList(),
    val debts: List<DebtEntity> = emptyList(),
    val debtPayments: List<DebtPaymentEntity> = emptyList(),
) {
    /** True si cada registro apunta a categorías, cuentas, metas y movimientos que vienen en la misma copia. */
    fun hasConsistentReferences(): Boolean {
        val categoryIds = categories.mapTo(HashSet()) { it.id }
        val accountIds = accounts.mapTo(HashSet()) { it.id }
        val goalIds = savingsGoals.mapTo(HashSet()) { it.id }
        val transactionIds = transactions.mapTo(HashSet()) { it.id }
        val planIds = spendingPlans.mapTo(HashSet()) { it.id }
        val debtIds = debts.mapTo(HashSet()) { it.id }
        val profileIsValid = workProfile?.let { profile ->
            (profile.categoryId == null || profile.categoryId in categoryIds) &&
                (profile.accountId == null || profile.accountId in accountIds) &&
                (profile.savingsGoalId == null || profile.savingsGoalId in goalIds)
        } ?: true
        return transactions.all { it.categoryId in categoryIds && it.accountId in accountIds } &&
            transfers.all { it.fromAccountId in accountIds && it.toAccountId in accountIds } &&
            budgets.all { it.categoryId in categoryIds } &&
            scheduledPayments.all { it.categoryId in categoryIds } &&
            recurringTransactions.all { it.categoryId in categoryIds && it.accountId in accountIds } &&
            goalContributions.all { it.goalId in goalIds } &&
            workPayments.all { it.transactionId in transactionIds && (it.planId == null || it.planId in planIds) } &&
            debtPayments.all { it.debtId in debtIds } &&
            profileIsValid
    }

    companion object {
        const val APP_ID = "rendi"
    }
}

sealed interface RestoreResult {
    data class Restored(val transactions: Int) : RestoreResult

    /** El archivo no es una copia de Rendi o está dañado. */
    data object InvalidFile : RestoreResult

    /** La copia viene de una versión más nueva de la app. */
    data object NewerVersion : RestoreResult
}
