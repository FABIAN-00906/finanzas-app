package com.fabianmarin.finanzas.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fabianmarin.finanzas.di.AppEntryPoint
import com.fabianmarin.finanzas.domain.model.CategoryTotal
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.summary.WeeklySummary
import com.fabianmarin.finanzas.domain.summary.WeeklySummaryComposer
import com.fabianmarin.finanzas.domain.work.WorkCalendar
import com.fabianmarin.finanzas.util.MoneyFormatter
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first

/** Cada domingo en la noche: lo que entró, lo que se gastó y lo que quedó en la semana. */
class WeeklySummaryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val dependencies = AppEntryPoint.from(applicationContext)
        if (!dependencies.userPreferencesRepository().preferences.first().notificationsEnabled) return Result.success()
        val today = LocalDate.now()
        val weekStart = WorkCalendar.weekStartOf(today)
        val weekEnd = weekStart.plusDays(6)
        val transactions = dependencies.transactionRepository()

        val expenses = transactions.observeRange(YearMonth.from(weekStart), YearMonth.from(weekEnd)).first()
            .filter { it.type == TransactionType.EXPENSE && !it.date.isBefore(weekStart) && !it.date.isAfter(weekEnd) }
        val top = expenses.groupBy { it.category }
            .map { (category, list) -> CategoryTotal(category, list.sumOf { it.amountCents }) }
            .maxByOrNull { it.totalCents }
        val work = dependencies.workRepository()
        val workEarned = work.observeProfile().first()?.let { profile ->
            val marks = work.observeMarks(weekStart, weekEnd).first()
            WorkCalendar.week(weekStart, profile.settings, marks, today).earnedCents
        }

        val summary = WeeklySummary(
            incomeCents = transactions.observeSum(TransactionType.INCOME, weekStart, weekEnd).first(),
            expenseCents = expenses.sumOf { it.amountCents },
            workEarnedCents = workEarned,
            topCategory = top,
            previousExpenseCents = transactions.observeSum(
                TransactionType.EXPENSE,
                weekStart.minusWeeks(1),
                weekStart.minusDays(1),
            ).first(),
        )
        WeeklySummaryComposer.compose(summary, MoneyFormatter::format)?.let { RendiNotifications.showWeeklySummary(applicationContext, it) }
        return Result.success()
    }
}
