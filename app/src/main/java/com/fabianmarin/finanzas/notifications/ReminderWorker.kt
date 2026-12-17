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

/** Revisa una vez al día los pagos por vencer y el plan, y publica los avisos que correspondan. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as FinanzasApp).container
        if (!container.userPreferencesRepository.preferences.value.notificationsEnabled) return Result.success()

        val today = LocalDate.now()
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
