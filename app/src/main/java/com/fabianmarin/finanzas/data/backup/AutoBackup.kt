package com.fabianmarin.finanzas.data.backup

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Copia automática: cada noche guarda todos los datos en un archivo dentro de la app.
 * Android sube esa carpeta a la cuenta de Google con la copia de seguridad del celular
 * (ver res/xml/backup_rules.xml), así que al cambiar de equipo los datos vuelven solos.
 */
class AutoBackup(directory: File, private val repository: BackupRepository) {

    private val file = File(directory, FILE_NAME)

    private val _lastSavedMillis = MutableStateFlow(file.takeIf(File::exists)?.lastModified())

    /** Cuándo se guardó la última copia, o null si todavía no hay. */
    val lastSavedMillis: StateFlow<Long?> = _lastSavedMillis.asStateFlow()

    suspend fun save() {
        val json = repository.exportJson()
        withContext(Dispatchers.IO) {
            file.parentFile?.mkdirs()
            // Se escribe aparte y se reemplaza de una: si se corta a la mitad la copia anterior sigue sana.
            val temp = File(file.parentFile, "$FILE_NAME.tmp")
            temp.writeText(json)
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }
        _lastSavedMillis.value = file.lastModified()
    }

    /** Reemplaza los datos por los de la copia automática; null si no hay copia. */
    suspend fun restore(): RestoreResult? {
        val json = withContext(Dispatchers.IO) { file.takeIf(File::exists)?.readText() } ?: return null
        return repository.restoreJson(json)
    }

    companion object {
        /** Carpeta dentro de filesDir; debe coincidir con las reglas de copia de seguridad. */
        const val FOLDER = "respaldos"
        const val FILE_NAME = "rendi-automatico.json"
    }
}
