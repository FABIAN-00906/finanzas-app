package com.fabianmarin.finanzas.ui.work

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.RecurringTransactionRepository
import com.fabianmarin.finanzas.data.repository.SavingsGoalRepository
import com.fabianmarin.finanzas.data.repository.ScheduledPaymentRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.data.repository.WorkRepository
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.goals.SavingsGoal
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.work.ColombianHolidays
import com.fabianmarin.finanzas.domain.work.DayMark
import com.fabianmarin.finanzas.domain.work.Holiday
import com.fabianmarin.finanzas.domain.work.PayCycle
import com.fabianmarin.finanzas.domain.work.PeriodExpenses
import com.fabianmarin.finanzas.domain.work.UpcomingExpenses
import com.fabianmarin.finanzas.domain.work.WorkCalendar
import com.fabianmarin.finanzas.domain.work.WorkDay
import com.fabianmarin.finanzas.domain.work.WorkOutlook
import com.fabianmarin.finanzas.domain.work.WorkPayment
import com.fabianmarin.finanzas.domain.work.WorkPeriod
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.domain.work.WorkSettings
import com.fabianmarin.finanzas.ui.undo.UndoManager
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Una semana del mes con lo que se gana en sus días dentro del mes y si ya se pagó. */
data class MonthWeek(val weekStart: LocalDate, val period: WorkPeriod, val payment: WorkPayment?)

data class WorkUiState(
    val isLoading: Boolean = true,
    /** null si todavía no se ha configurado la tarifa. */
    val profile: WorkProfile? = null,
    val today: LocalDate = LocalDate.now(),
    val weekStart: LocalDate = WorkCalendar.weekStartOf(today),
    val week: WorkOutlook? = null,
    val weekPayment: WorkPayment? = null,
    val month: YearMonth = YearMonth.from(today),
    val monthOutlook: WorkOutlook? = null,
    val monthWeeks: List<MonthWeek> = emptyList(),
    /** Próximos festivos desde hoy, para planear. */
    val upcomingHolidays: List<Holiday> = emptyList(),
) {
    val isConfigured: Boolean get() = profile?.settings?.isConfigured == true
    val isCurrentWeek: Boolean get() = weekStart == WorkCalendar.weekStartOf(today)
    val monthPaidCents: Long get() = monthWeeks.mapNotNull { it.payment }.sumOf { it.amountCents }

    /** Se puede registrar el pago si la semana tiene días trabajados o por trabajar y no se ha pagado. */
    val canRegisterPayment: Boolean get() = weekPayment == null && (week?.period?.totalCents ?: 0) > 0
}

/** Gastos que tiene que cubrir el pago de la semana y gastos del mes. */
private data class CycleExpenses(val cycle: PayCycle, val week: PeriodExpenses, val month: PeriodExpenses)

/** Datos para el formulario de configuración. */
data class WorkSetupOptions(
    val incomeCategories: List<Category> = emptyList(),
    val accounts: List<Account> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WorkViewModel @Inject constructor(
    private val workRepository: WorkRepository,
    private val transactionRepository: TransactionRepository,
    private val scheduledPaymentRepository: ScheduledPaymentRepository,
    private val recurringRepository: RecurringTransactionRepository,
    categoryRepository: CategoryRepository,
    accountRepository: AccountRepository,
    savingsGoalRepository: SavingsGoalRepository,
    private val undoManager: UndoManager,
    private val clock: Clock,
) : ViewModel() {

    private val selectedWeek = MutableStateFlow(WorkCalendar.weekStartOf(LocalDate.now(clock)))

    val uiState: StateFlow<WorkUiState> = selectedWeek
        .flatMapLatest(::observeWeek)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkUiState(today = LocalDate.now(clock)))

    val setupOptions: StateFlow<WorkSetupOptions> = combine(
        categoryRepository.observeByType(TransactionType.INCOME),
        accountRepository.observeAccounts().map { accounts -> accounts.filter { !it.archived } },
        savingsGoalRepository.observeGoals(),
        ::WorkSetupOptions,
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WorkSetupOptions())

    private fun observeWeek(weekStart: LocalDate): Flow<WorkUiState> {
        val today = LocalDate.now(clock)
        val month = WorkCalendar.monthOfWeek(weekStart)
        val monthStart = month.atDay(1)
        val monthEnd = month.atEndOfMonth()
        // Rango que cubre todas las semanas que tocan el mes (incluye la semana elegida).
        val rangeStart = WorkCalendar.weekStartOf(monthStart)
        val rangeEnd = WorkCalendar.weekStartOf(monthEnd).plusDays(6)

        // Lo que tiene que cubrir el pago de la semana: del día en que llega al día antes del siguiente.
        val cycle = combine(workRepository.observeProfile(), workRepository.observePayments(weekStart, weekStart)) { profile, paid ->
            WorkCalendar.payCycle(weekStart, profile?.payDay, paid.firstOrNull()?.paidOn)
        }.distinctUntilChanged()

        val expenses = cycle.flatMapLatest { payCycle ->
            combine(
                scheduledPaymentRepository.observePending(),
                recurringRepository.observeAll(),
                transactionRepository.observeSum(TransactionType.EXPENSE, payCycle.start, payCycle.end),
                transactionRepository.observeSum(TransactionType.EXPENSE, monthStart, monthEnd),
            ) { payments, recurring, cycleSpent, monthSpent ->
                CycleExpenses(
                    cycle = payCycle,
                    week = PeriodExpenses(cycleSpent, UpcomingExpenses.between(payments, recurring, payCycle.start, payCycle.end)),
                    month = PeriodExpenses(monthSpent, UpcomingExpenses.between(payments, recurring, monthStart, monthEnd)),
                )
            }
        }

        return combine(
            workRepository.observeProfile(),
            workRepository.observeMarks(rangeStart, rangeEnd),
            workRepository.observePayments(rangeStart, rangeEnd),
            expenses,
        ) { profile, marks, payments, (payCycle, weekExpenses, monthExpenses) ->
            val settings = profile?.settings ?: WorkSettings()
            val weekPeriod = WorkCalendar.week(weekStart, settings, marks, today)
            val monthPeriod = WorkCalendar.month(month, settings, marks, today)
            val paymentsByWeek = payments.associateBy { it.weekStart }
            WorkUiState(
                isLoading = false,
                profile = profile,
                today = today,
                weekStart = weekStart,
                week = WorkOutlook(weekPeriod, weekExpenses, payCycle),
                weekPayment = paymentsByWeek[weekStart],
                month = month,
                monthOutlook = WorkOutlook(monthPeriod, monthExpenses),
                monthWeeks = WorkCalendar.weekStartsIn(month).map { start ->
                    MonthWeek(start, monthPeriod.slice(start, start.plusDays(6)), paymentsByWeek[start])
                },
                upcomingHolidays = ColombianHolidays.between(today, today.plusDays(HOLIDAY_HORIZON_DAYS)).take(MAX_HOLIDAYS),
            )
        }
    }

    fun previousWeek() = selectedWeek.update { it.minusWeeks(1) }

    fun nextWeek() = selectedWeek.update { it.plusWeeks(1) }

    fun goToCurrentWeek() = selectedWeek.update { WorkCalendar.weekStartOf(LocalDate.now(clock)) }

    fun openWeek(weekStart: LocalDate) = selectedWeek.update { weekStart }

    /** Cambia un día entre trabajado y no trabajado. */
    fun toggleDay(day: WorkDay) = mark(day, WorkCalendar.toggledMark(day))

    /** Guarda si se trabajó (o se va a trabajar) en [day]. */
    fun answerDay(day: WorkDay, worked: Boolean) = mark(day, DayMark(worked))

    /**
     * Guarda que en [day] se pagó un valor distinto (medio día, horas extra, un bono).
     * Devuelve false si el valor no es válido.
     */
    fun adjustDay(day: WorkDay, amountText: String, note: String): Boolean {
        val amount = MoneyFormatter.parseToCents(amountText)?.takeIf { it > 0 } ?: return false
        val rate = uiState.value.profile?.settings?.dailyRateCents
        mark(day, DayMark(worked = true, amountCents = amount.takeIf { it != rate }, note = note.trim().ifEmpty { null }))
        return true
    }

    /** Quita lo que se marcó en [day] y vuelve a lo que supone la app. */
    fun resetDay(day: WorkDay) {
        viewModelScope.launch { workRepository.setMark(day.date, null) }
    }

    private fun mark(day: WorkDay, mark: DayMark) {
        viewModelScope.launch { workRepository.setMark(day.date, mark) }
    }

    /** Guarda la configuración. Devuelve false si la tarifa no es válida o no hay días elegidos. */
    fun saveProfile(rateText: String, profile: WorkProfile): Boolean {
        val rate = MoneyFormatter.parseToCents(rateText)?.takeIf { it > 0 } ?: return false
        if (profile.settings.usualDays.isEmpty()) return false
        viewModelScope.launch {
            workRepository.saveProfile(profile.copy(settings = profile.settings.copy(dailyRateCents = rate)))
        }
        return true
    }

    /** Registra el pago de la semana elegida como ingreso. Devuelve false si el monto no es válido. */
    fun registerPayment(amountText: String): Boolean {
        val amount = MoneyFormatter.parseToCents(amountText)?.takeIf { it > 0 } ?: return false
        val weekStart = uiState.value.weekStart
        // Lo que vence antes del próximo pago sale de este: se avisa que ya quedó apartado.
        val reserved = uiState.value.week?.expenses?.upcomingCents ?: 0
        viewModelScope.launch {
            workRepository.registerPayment(weekStart, amount, LocalDate.now(clock))?.let { undo ->
                val profile = uiState.value.profile
                val saved = profile?.takeIf { it.savingsGoalId != null }?.savingsFor(amount) ?: 0
                val extras = listOfNotNull(
                    "${MoneyFormatter.format(saved)} a tu meta".takeIf { saved > 0 },
                    "${MoneyFormatter.format(reserved)} apartados para pagos".takeIf { reserved > 0 },
                    "plan de la semana listo".takeIf { profile?.autoPlan == true },
                )
                val tail = if (extras.isEmpty()) "" else ": " + extras.joinToString(" y ")
                undoManager.offer("💸 Pago de ${MoneyFormatter.format(amount)} registrado$tail", undo)
            }
        }
        return true
    }

    fun removePayment() {
        val weekStart = uiState.value.weekStart
        viewModelScope.launch {
            workRepository.removePayment(weekStart)?.let { undo -> undoManager.offer("Pago de la semana eliminado", undo) }
        }
    }

    private companion object {
        const val HOLIDAY_HORIZON_DAYS = 60L
        const val MAX_HOLIDAYS = 3
    }
}
