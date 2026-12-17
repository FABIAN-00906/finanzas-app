package com.fabianmarin.finanzas.data.backup

import android.content.ContentResolver
import android.net.Uri
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lee y escribe archivos que el usuario elige con el selector del sistema (Drive, Descargas, etc.). */
@Singleton
class DocumentFiles @Inject constructor(private val contentResolver: ContentResolver) {

    suspend fun write(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val stream = contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No se pudo abrir $uri")
        stream.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
    }

    suspend fun read(uri: Uri): String = withContext(Dispatchers.IO) {
        val stream = contentResolver.openInputStream(uri) ?: throw IOException("No se pudo abrir $uri")
        stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }
}
