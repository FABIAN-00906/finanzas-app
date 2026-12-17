package com.fabianmarin.finanzas.ui.undo

import com.fabianmarin.finanzas.domain.model.UndoAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

/** Aviso con la opción "Deshacer". */
class UndoEvent(val message: String, internal val action: UndoAction)

/**
 * Centraliza los avisos de "Deshacer" para que sobrevivan a la pantalla que los creó
 * (por ejemplo, al borrar un movimiento el editor se cierra pero el aviso sigue en la pantalla anterior).
 * La acción se ejecuta en [scope], que vive lo que vive la app.
 */
class UndoManager(private val scope: CoroutineScope) {
    private val _events = MutableSharedFlow<UndoEvent>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val events: SharedFlow<UndoEvent> = _events.asSharedFlow()

    fun offer(message: String, action: UndoAction) {
        _events.tryEmit(UndoEvent(message, action))
    }

    fun undo(event: UndoEvent) {
        scope.launch { event.action.undo() }
    }
}
