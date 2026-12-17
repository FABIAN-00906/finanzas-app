package com.fabianmarin.finanzas.ui.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.ScheduledPaymentRepository
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.PaymentScheduleCalculator
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.payments.ScheduleSummary
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import com.fabianmarin.finanzas.ui.undo.UndoManager
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PaymentsUiState(
    val summary: ScheduleSummary? = null,
    val isLoading: Boolean = true,
)

@HiltViewModel
class PaymentsViewModel @Inject constructor(
    private val paymentRepository: ScheduledPaymentRepository,
    accountRepository: AccountRepository,
    categoryRepository: CategoryRepository,
    private val undoManager: UndoManager,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    val uiState: StateFlow<PaymentsUiState> = combine(
        paymentRepository.observePending(),
        accountRepository.observeTotalBalance(),
    ) { payments, balance ->
        PaymentsUiState(summary = PaymentScheduleCalculator.compute(payments, balance, today), isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PaymentsUiState())

    val categories: StateFlow<List<Category>> = categoryRepository.observeByUsage(TransactionType.EXPENSE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Guarda el pago. Devuelve false si el monto no es válido. */
    fun save(
        id: Long?,
        name: String,
        amountText: String,
        categoryId: Long,
        dueDate: LocalDate,
        recurrence: Recurrence,
    ): Boolean {
        val cents = MoneyFormatter.parseToCents(amountText)?.takeIf { it > 0 } ?: return false
        viewModelScope.launch {
            paymentRepository.save(id, name.ifBlank { "Pago" }, cents, categoryId, dueDate, recurrence)
        }
        return true
    }

    fun markPaid(payment: ScheduledPayment, registerExpense: Boolean) {
        viewModelScope.launch {
            val undo = paymentRepository.markPaid(payment, registerExpense, LocalDate.now()) ?: return@launch
            val message = buildString {
                append("✅ ${payment.name} pagado")
                if (registerExpense) append(" y registrado como gasto")
            }
            undoManager.offer(message, undo)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { paymentRepository.delete(id) }
    }
}
