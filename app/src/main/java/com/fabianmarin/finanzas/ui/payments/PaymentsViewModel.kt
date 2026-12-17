package com.fabianmarin.finanzas.ui.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.ScheduledPaymentRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.PaymentScheduleCalculator
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.payments.ScheduleSummary
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import com.fabianmarin.finanzas.util.MoneyFormatter
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PaymentsUiState(
    val summary: ScheduleSummary? = null,
    val isLoading: Boolean = true,
)

class PaymentsViewModel(
    private val paymentRepository: ScheduledPaymentRepository,
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
) : ViewModel() {

    private val today: LocalDate = LocalDate.now()

    val uiState: StateFlow<PaymentsUiState> = combine(
        paymentRepository.observePending(),
        transactionRepository.observeBalance(),
    ) { payments, balance ->
        PaymentsUiState(summary = PaymentScheduleCalculator.compute(payments, balance, today), isLoading = false)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PaymentsUiState())

    val categories: StateFlow<List<Category>> = categoryRepository.observeByUsage(TransactionType.EXPENSE)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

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
            paymentRepository.markPaid(payment, registerExpense, LocalDate.now())
            _message.value = buildString {
                append("✅ ${payment.name} pagado")
                if (registerExpense) append(" y registrado como gasto")
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { paymentRepository.delete(id) }
    }

    fun messageShown() {
        _message.value = null
    }
}
