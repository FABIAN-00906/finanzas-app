package com.fabianmarin.finanzas.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Mantiene el widget al día mientras la app está abierta: cada cambio en los datos lo redibuja. */
object WidgetUpdater {
    fun start(context: Context, loader: WidgetSummaryLoader, scope: CoroutineScope) {
        scope.launch {
            loader.changes()
                .distinctUntilChanged()
                // El primer valor es el estado actual, que el widget ya muestra.
                .drop(1)
                .conflate()
                .collect { RendiWidget().updateAll(context) }
        }
    }
}
