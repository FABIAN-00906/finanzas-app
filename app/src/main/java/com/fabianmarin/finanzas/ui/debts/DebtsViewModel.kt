package com.fabianmarin.finanzas.ui.debts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.DebtRepository
import com.fabianmarin.finanzas.domain.debts.Debt
import com.fabianmarin.finanzas.domain.debts.DebtCalculator
import com.fabianmarin.finanzas.domain.debts.DebtDirection
import com.fabianmarin.finanzas.domain.debts.DebtPayment
import com.fabianmarin.finanzas.domain.debts.DebtSummary
import com.fabianmarin.finanzas.ui.undo.UndoManager
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DebtsUiState(
    val isLoading: Boolean = true,
    /** Todas las deudas, ordenadas; la pantalla filtra por [filter]. */
    val debts: List<Debt> = emptyList(),
    val summary: DebtSummary = DebtSummary(0, 0, 0),
    val filter: DebtDirection? = null,
    val today: LocalDate = LocalDate.now(),
) {
    val visible: List<Debt> get() = filter?.let { direction -> debts.filter { it.direction == direction } } ?: debts
}

enum class PaymentResult { SAVED, INVALID_AMOUNT, TOO_MUCH }

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DebtsViewModel @Inject constructor(
    private val repository: DebtRepository,
    private val undoManager: UndoManager,
    private val clock: Clock,
) : ViewModel() {

    private val filter = MutableStateFlow<DebtDirection?>(null)
    private val selectedId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<DebtsUiState> = combine(repository.observeDebts(), filter) { debts, direction ->
        val today = LocalDate.now(clock)
        DebtsUiState(
            isLoading = false,
            debts = DebtCalculator.sorted(debts, today),
            summary = DebtCalculator.summary(debts),
            filter = direction,
            today = today,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DebtsUiState(today = LocalDate.now(clock)))

    /** Abonos de la deuda abierta en el detalle. */
    val payments: StateFlow<List<DebtPayment>> = selectedId
        .flatMapLatest { id -> id?.let(repository::observePayments) ?: flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setFilter(direction: DebtDirection?) {
        filter.value = direction
    }

    fun select(id: Long?) {
        selectedId.value = id
    }

    /** Guarda la deuda. Devuelve false si falta la persona o el valor. */
    @Suppress("LongParameterList")
    fun save(id: Long?, person: String, direction: DebtDirection, amountText: String, dueDate: LocalDate?, note: String): Boolean {
        val amount = MoneyFormatter.parseToCents(amountText)?.takeIf { it > 0 } ?: return false
        if (person.isBlank()) return false
        val date = uiState.value.debts.firstOrNull { it.id == id }?.date ?: LocalDate.now(clock)
        viewModelScope.launch { repository.save(id, person, direction, amount, date, dueDate, note) }
        return true
    }

    fun delete(debt: Debt) {
        if (selectedId.value == debt.id) selectedId.value = null
        viewModelScope.launch {
            repository.delete(debt.id)?.let { undo -> undoManager.offer("Deuda con ${debt.person} eliminada", undo) }
        }
    }

    /** Registra un abono; se valida antes de guardar para avisar en el formulario. */
    fun pay(debt: Debt, amountText: String, onResult: (PaymentResult) -> Unit) {
        val amount = MoneyFormatter.parseToCents(amountText)?.takeIf { it > 0 }
        when {
            amount == null -> onResult(PaymentResult.INVALID_AMOUNT)

            !DebtCalculator.isValidPayment(debt, amount) -> onResult(PaymentResult.TOO_MUCH)

            else -> viewModelScope.launch {
                val saved = repository.addPayment(debt.id, amount, LocalDate.now(clock))
                onResult(if (saved) PaymentResult.SAVED else PaymentResult.TOO_MUCH)
            }
        }
    }

    fun settle(debt: Debt) {
        viewModelScope.launch {
            repository.settle(debt.id, LocalDate.now(clock))?.let { undo ->
                undoManager.offer("✅ Deuda con ${debt.person} saldada", undo)
            }
        }
    }

    fun deletePayment(payment: DebtPayment) {
        viewModelScope.launch {
            repository.deletePayment(payment.id)?.let { undo -> undoManager.offer("Abono eliminado", undo) }
        }
    }
}
