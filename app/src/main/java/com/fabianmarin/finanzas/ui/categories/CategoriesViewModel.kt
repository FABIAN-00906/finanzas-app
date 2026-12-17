package com.fabianmarin.finanzas.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.domain.model.CategoryUsage
import com.fabianmarin.finanzas.domain.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CategoriesViewModel @Inject constructor(private val repository: CategoryRepository) : ViewModel() {

    private val _type = MutableStateFlow(TransactionType.EXPENSE)
    val type: StateFlow<TransactionType> = _type.asStateFlow()

    val categories: StateFlow<List<CategoryUsage>> = _type
        .flatMapLatest { repository.observeForManagement(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setType(type: TransactionType) {
        _type.value = type
    }

    /** Guarda la categoría. Devuelve false si el nombre está vacío. */
    fun save(id: Long?, name: String, iconKey: String, color: Long): Boolean {
        if (name.isBlank()) return false
        viewModelScope.launch { repository.save(id, name, iconKey, color, _type.value) }
        return true
    }

    fun setHidden(usage: CategoryUsage, hidden: Boolean) {
        viewModelScope.launch {
            repository.setHidden(usage.category.id, hidden)
            _message.value = if (hidden) "${usage.category.name} quedó oculta" else "${usage.category.name} vuelve a estar visible"
        }
    }

    fun delete(usage: CategoryUsage) {
        viewModelScope.launch {
            val deleted = repository.delete(usage.category.id)
            _message.value = if (deleted) {
                "${usage.category.name} eliminada"
            } else {
                "${usage.category.name} tiene movimientos: ocúltala en lugar de borrarla"
            }
        }
    }

    fun messageShown() {
        _message.value = null
    }
}
