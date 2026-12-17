package com.fabianmarin.finanzas.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fabianmarin.finanzas.FinanzasApp
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.plan.PlanCalculator
import com.fabianmarin.finanzas.domain.reminders.ReminderComposer
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** Una vez al día: registra los movimientos fijos y avisa de pagos por vencer y del plan. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as FinanzasApp).container
        val today = LocalDate.now()
        // Los movimientos fijos se registran aunque la app no se abra ese día.
        container.recurringTransactionRepository.applyDue(today)
        if (!container.userPreferencesRepository.preferences.first().notificationsEnabled) return Result.success()

        val transactions = container.transactionRepository
        val payments = container.scheduledPaymentRepository.getPendingUntil(today.plusDays(1))
        val available = container.accountRepository.observeTotalBalance().first()
        val plan = container.spendingPlanRepository.observeActive(today).first()?.let { plan ->
            PlanCalculator.progress(
                plan = plan,
                spentCents = transactions.observeSum(TransactionType.EXPENSE, plan.startDate, today).first(),
                spentTodayCents = transactions.observeSum(TransactionType.EXPENSE, today, today).first(),
                today = today,
            )
        }

        RendiNotifications.show(applicationContext, ReminderComposer.compose(payments, available, plan, today))
        return Result.success()
    }
}
