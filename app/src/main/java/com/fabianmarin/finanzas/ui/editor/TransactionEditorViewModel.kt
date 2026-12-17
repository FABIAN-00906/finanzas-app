package com.fabianmarin.finanzas.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.ui.navigation.Routes
import com.fabianmarin.finanzas.ui.undo.UndoManager
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TransactionEditorUiState(
    val isEditing: Boolean = false,
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val date: LocalDate = LocalDate.now(),
    val note: String = "",
    val amountError: String? = null,
    val categoryError: String? = null,
    val isSaving: Boolean = false,
    val finished: Boolean = false,
) {
    val parsedAmountCents: Long? get() = MoneyFormatter.parseToCents(amountText)
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TransactionEditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    private val accountRepository: AccountRepository,
    private val undoManager: UndoManager,
) : ViewModel() {

    private val transactionId: Long? =
        savedStateHandle.get<Long>(Routes.ARG_TRANSACTION_ID)?.takeIf { it > 0 }

    private val initialType: TransactionType =
        savedStateHandle.get<String>(Routes.ARG_TRANSACTION_TYPE)
            ?.let { raw -> TransactionType.entries.firstOrNull { it.name == raw } }
            ?: TransactionType.EXPENSE

    private val _uiState = MutableStateFlow(
        TransactionEditorUiState(isEditing = transactionId != null, type = initialType),
    )
    val uiState: StateFlow<TransactionEditorUiState> = _uiState.asStateFlow()

    /** Categoría original del movimiento que se edita: se muestra aunque esté oculta. */
    private val originalCategoryId = MutableStateFlow<Long?>(null)

    /** Categorías disponibles para el tipo seleccionado (ingreso o gasto). */
    val categories: StateFlow<List<Category>> = combine(
        _uiState.map { it.type }.distinctUntilChanged(),
        originalCategoryId,
    ) { type, original -> type to original }
        .flatMapLatest { (type, original) -> categoryRepository.observeByType(type, alwaysInclude = original) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Cuentas activas; la del movimiento que se edita se muestra aunque esté archivada. */
    val accounts: StateFlow<List<Account>> = combine(accountRepository.observeAccounts(), _uiState) { accounts, state ->
        accounts.filter { !it.archived || it.id == state.accountId }
    }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        transactionId?.let { id ->
            viewModelScope.launch {
                val entity = transactionRepository.getById(id) ?: return@launch
                originalCategoryId.value = entity.categoryId
                _uiState.update {
                    it.copy(
                        type = entity.type,
                        amountText = MoneyFormatter.toEditableText(entity.amountCents),
                        categoryId = entity.categoryId,
                        accountId = entity.accountId,
                        date = LocalDate.ofEpochDay(entity.epochDay),
                        note = entity.note,
                    )
                }
            }
        }
    }

    fun setType(type: TransactionType) = _uiState.update {
        if (it.type == type) it else it.copy(type = type, categoryId = null, categoryError = null)
    }

    fun setAmount(text: String) {
        // Solo se permiten dígitos y separadores decimales/miles.
        val filtered = text.filter { it.isDigit() || it == ',' || it == '.' }.take(15)
        _uiState.update { it.copy(amountText = filtered, amountError = null) }
    }

    fun setCategory(categoryId: Long) = _uiState.update { it.copy(categoryId = categoryId, categoryError = null) }

    fun setAccount(accountId: Long) = _uiState.update { it.copy(accountId = accountId) }

    fun setDate(date: LocalDate) = _uiState.update { it.copy(date = date) }

    fun setNote(note: String) = _uiState.update { it.copy(note = note.take(80)) }

    fun save() {
        val state = _uiState.value
        val amount = state.parsedAmountCents
        val amountError = if (amount == null) "Ingresa un monto válido" else null
        val categoryError = if (state.categoryId == null) "Selecciona una categoría" else null
        if (amountError != null || categoryError != null || amount == null || state.categoryId == null) {
            _uiState.update { it.copy(amountError = amountError, categoryError = categoryError) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            transactionRepository.save(
                id = transactionId,
                amountCents = amount,
                type = state.type,
                categoryId = state.categoryId,
                note = state.note,
                date = state.date,
                accountId = state.accountId ?: accountRepository.defaultAccountId(),
            )
            _uiState.update { it.copy(isSaving = false, finished = true) }
        }
    }

    fun delete() {
        val id = transactionId ?: return
        viewModelScope.launch {
            transactionRepository.delete(id)?.let { undo -> undoManager.offer("Movimiento eliminado", undo) }
            _uiState.update { it.copy(finished = true) }
        }
    }
}
