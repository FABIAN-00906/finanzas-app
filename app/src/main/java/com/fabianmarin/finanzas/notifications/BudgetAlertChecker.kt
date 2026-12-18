package com.fabianmarin.finanzas.notifications

import android.content.Context
import com.fabianmarin.finanzas.data.preferences.UserPreferencesRepository
import com.fabianmarin.finanzas.data.repository.BudgetRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.budget.BudgetAlerts
import com.fabianmarin.finanzas.domain.budget.BudgetCalculator
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Revisa los presupuestos del mes y avisa una vez al llegar al 80% y otra al pasarse. */
@Singleton
class BudgetAlertChecker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val budgetRepository: BudgetRepository,
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    private val preferences: UserPreferencesRepository,
) {
    // Dos gastos seguidos no deben mandar el mismo aviso dos veces.
    private val mutex = Mutex()

    /** Mientras la app está abierta revisa después de cada cambio en los gastos del mes. */
    @OptIn(FlowPreview::class)
    fun watch(scope: CoroutineScope) {
        scope.launch {
            val month = YearMonth.now()
            transactionRepository.observeSum(TransactionType.EXPENSE, month.atDay(1), month.atEndOfMonth())
                .distinctUntilChanged()
                .debounce(CHECK_DELAY_MS)
                .collect { check() }
        }
    }

    suspend fun check(today: LocalDate = LocalDate.now()) = mutex.withLock {
        if (!preferences.preferences.first().notificationsEnabled) return@withLock
        val month = YearMonth.from(today)
        val progress = BudgetCalculator.progress(
            budgetRepository.observeMonth(month).first(),
            categoryRepository.observeByType(TransactionType.EXPENSE).first(),
            transactionRepository.observeTotalsByCategory(TransactionType.EXPENSE, month).first(),
        )
        val pending = BudgetAlerts.pending(progress, month, preferences.sentBudgetAlerts.first(), MoneyFormatter::format)
        if (pending.isEmpty() || !RendiNotifications.canNotify(context)) return@withLock
        RendiNotifications.showBudgetAlerts(context, pending.map { it.second })
        preferences.markBudgetAlertsSent(pending.map { it.first }.toSet(), BudgetAlerts.monthPrefix(month))
    }

    private companion object {
        // Se espera un momento para no avisar a mitad de varios gastos seguidos.
        const val CHECK_DELAY_MS = 1_500L
    }
}
