package com.fabianmarin.finanzas.ui.quickadd

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.accounts.Account
import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.voice.VoiceEntryParser
import com.fabianmarin.finanzas.ui.undo.UndoManager
import com.fabianmarin.finanzas.util.MoneyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QuickAddUiState(
    val type: TransactionType = TransactionType.EXPENSE,
    val amountText: String = "",
    val categoryId: Long? = null,
    val accountId: Long? = null,
    val note: String = "",
    val error: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QuickAddViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val transactionRepository: TransactionRepository,
    private val accountRepository: AccountRepository,
    private val undoManager: UndoManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuickAddUiState())
    val uiState: StateFlow<QuickAddUiState> = _uiState.asStateFlow()

    /** Categorías más usadas primero, para registrar con el menor número de toques. */
    val categories: StateFlow<List<Category>> = _uiState
        .distinctUntilChangedBy { it.type }
        .flatMapLatest { categoryRepository.observeByUsage(it.type) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val accounts: StateFlow<List<Account>> = accountRepository.observeAccounts()
        .map { accounts -> accounts.filter { !it.archived } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _saved = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** Avisa cada vez que se guarda, para cerrar la hoja. */
    val saved: SharedFlow<Unit> = _saved.asSharedFlow()

    fun setType(type: TransactionType) = _uiState.update {
        if (it.type == type) it else it.copy(type = type, categoryId = null, error = null)
    }

    fun pressKey(key: AmountKey) = _uiState.update { it.copy(amountText = AmountInput.apply(it.amountText, key), error = null) }

    fun setCategory(id: Long) = _uiState.update { it.copy(categoryId = id, error = null) }

    fun setAccount(id: Long) = _uiState.update { it.copy(accountId = id) }

    fun setNote(note: String) = _uiState.update { it.copy(note = note.take(MAX_NOTE)) }

    /** Llena el registro con lo dictado: "gasté 12 mil en almuerzo", "me pagaron 400 mil". */
    fun applyVoice(text: String) {
        viewModelScope.launch {
            val all = TransactionType.entries.flatMap { categoryRepository.observeByUsage(it).first() }
            val entry = VoiceEntryParser.parse(text, all)
            if (entry.amountCents == null && entry.category == null) {
                _uiState.update { it.copy(error = "No te entendí. Prueba: \"gasté 12 mil en almuerzo\"") }
                return@launch
            }
            _uiState.update { current ->
                val type = entry.type ?: current.type
                current.copy(
                    type = type,
                    amountText = entry.amountCents?.let(MoneyFormatter::toEditableText) ?: current.amountText,
                    categoryId = entry.category?.takeIf { it.type == type }?.id ?: current.categoryId.takeIf { type == current.type },
                    note = entry.note.ifBlank { current.note }.take(MAX_NOTE),
                    error = null,
                )
            }
        }
    }

    /** Guarda con la fecha de hoy. Si no se eligió categoría usa la más usada. */
    fun save() {
        val state = _uiState.value
        val amount = MoneyFormatter.parseToCents(state.amountText)
        if (amount == null) {
            _uiState.update { it.copy(error = "Escribe cuánto fue") }
            return
        }
        val category = categories.value.firstOrNull { it.id == state.categoryId } ?: categories.value.firstOrNull()
        if (category == null) {
            _uiState.update { it.copy(error = "Elige una categoría") }
            return
        }
        viewModelScope.launch {
            val id = transactionRepository.save(
                id = null,
                amountCents = amount,
                type = state.type,
                categoryId = category.id,
                note = state.note,
                date = LocalDate.now(),
                accountId = state.accountId ?: accountRepository.defaultAccountId(),
            )
            val kind = if (state.type == TransactionType.EXPENSE) "Gasto" else "Ingreso"
            undoManager.offer("✅ $kind de ${MoneyFormatter.format(amount)} en ${category.name}") { transactionRepository.delete(id) }
            _saved.tryEmit(Unit)
            // Se conserva el tipo y la cuenta para registrar varios seguidos.
            _uiState.value = QuickAddUiState(type = state.type, accountId = state.accountId)
        }
    }
}

private const val MAX_NOTE = 60
