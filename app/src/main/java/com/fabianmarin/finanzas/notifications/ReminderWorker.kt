package com.fabianmarin.finanzas.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fabianmarin.finanzas.di.AppEntryPoint
import com.fabianmarin.finanzas.domain.debts.DebtReminders
import com.fabianmarin.finanzas.domain.reminders.ReminderComposer
import com.fabianmarin.finanzas.util.MoneyFormatter
import java.time.LocalDate
import kotlinx.coroutines.flow.first

/** Una vez al día: registra los movimientos fijos y avisa de pagos por vencer, del plan, de deudas y de presupuestos. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dependencies = AppEntryPoint.from(applicationContext)
        val today = LocalDate.now()
        // Los movimientos fijos se registran aunque la app no se abra ese día.
        dependencies.recurringTransactionRepository().applyDue(today)
        if (!dependencies.userPreferencesRepository().preferences.first().notificationsEnabled) return Result.success()

        val payments = dependencies.scheduledPaymentRepository().getPendingUntil(today.plusDays(1))
        val available = dependencies.accountRepository().observeTotalBalance().first()
        val plan = dependencies.planProgressRepository().get(today)

        RendiNotifications.show(applicationContext, ReminderComposer.compose(payments, available, plan, today))

        val debts = dependencies.debtRepository().observeDebts().first()
        val debtReminders = DebtReminders.compose(debts, today, MoneyFormatter::format).map { reminder ->
            val message = debts.firstOrNull { it.id == reminder.debtId }
                ?.takeIf { reminder.canCollect }
                ?.let { DebtReminders.collectMessage(it, today, MoneyFormatter::format) }
            reminder to message
        }
        RendiNotifications.showDebtReminders(applicationContext, debtReminders)

        // Por si un gasto se registró sin abrir la app (movimientos fijos, gasto rápido desde el widget).
        dependencies.budgetAlertChecker().check(today)
        return Result.success()
    }
}
