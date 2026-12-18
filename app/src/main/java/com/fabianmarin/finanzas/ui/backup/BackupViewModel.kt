package com.fabianmarin.finanzas.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fabianmarin.finanzas.data.backup.AutoBackup
import com.fabianmarin.finanzas.data.backup.BackupRepository
import com.fabianmarin.finanzas.data.backup.DocumentFiles
import com.fabianmarin.finanzas.data.backup.RestoreResult
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupUiState(val isWorking: Boolean = false, val message: String? = null)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val repository: BackupRepository,
    private val files: DocumentFiles,
    private val autoBackup: AutoBackup,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BackupUiState())
    val uiState: StateFlow<BackupUiState> = _uiState.asStateFlow()

    /** Cuándo se guardó la última copia automática. */
    val lastAutoBackupMillis: StateFlow<Long?> = autoBackup.lastSavedMillis

    fun backupFileName(today: LocalDate = LocalDate.now()) = "rendi-copia-$today.json"

    fun csvFileName(today: LocalDate = LocalDate.now()) = "rendi-movimientos-$today.csv"

    fun exportBackup(uri: Uri) = run("No se pudo guardar la copia") {
        files.write(uri, repository.exportJson())
        "✅ Copia guardada. Guárdala en Drive o en tu correo para no perderla."
    }

    fun exportCsv(uri: Uri) = run("No se pudo exportar") {
        files.write(uri, repository.exportCsv())
        "✅ Movimientos exportados. Ábrelos con Excel o Google Sheets."
    }

    fun restore(uri: Uri) = run("No se pudo leer el archivo") {
        restoreMessage(repository.restoreJson(files.read(uri)))
    }

    fun saveAutoBackupNow() = run("No se pudo guardar la copia automática") {
        autoBackup.save()
        "✅ Copia automática al día"
    }

    fun restoreAutoBackup() = run("No se pudo leer la copia automática") {
        autoBackup.restore()?.let(::restoreMessage) ?: "Todavía no hay copia automática"
    }

    private fun restoreMessage(result: RestoreResult): String = when (result) {
        is RestoreResult.Restored -> "✅ Copia restaurada con ${result.transactions} movimientos"
        RestoreResult.InvalidFile -> "Ese archivo no es una copia válida de Rendi"
        RestoreResult.NewerVersion -> "La copia es de una versión más nueva de Rendi. Actualiza la app primero."
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    private fun run(errorMessage: String, block: suspend () -> String) {
        if (_uiState.value.isWorking) return
        _uiState.update { it.copy(isWorking = true) }
        viewModelScope.launch {
            val message = try {
                block()
            } catch (_: IOException) {
                errorMessage
            } catch (_: SecurityException) {
                errorMessage
            }
            _uiState.update { BackupUiState(isWorking = false, message = message) }
        }
    }
}
