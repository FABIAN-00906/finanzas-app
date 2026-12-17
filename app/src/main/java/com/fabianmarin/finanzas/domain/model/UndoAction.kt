package com.fabianmarin.finanzas.domain.model

/** Acción que revierte un cambio ya guardado; la devuelven las operaciones que se pueden deshacer. */
fun interface UndoAction {
    suspend fun undo()
}
