package com.fabianmarin.finanzas.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Mantiene los widgets al día mientras la app está abierta: cada cambio en los datos los redibuja. */
object WidgetUpdater {
    fun start(context: Context, summaryLoader: WidgetSummaryLoader, workLoader: WorkWidgetLoader, scope: CoroutineScope) {
        redrawOnChange(context, summaryLoader.changes(), RendiWidget(), scope)
        redrawOnChange(context, workLoader.changes(), WorkWidget(), scope)
    }

    private fun redrawOnChange(context: Context, changes: Flow<Any>, widget: GlanceAppWidget, scope: CoroutineScope) {
        scope.launch {
            changes
                .distinctUntilChanged()
                // El primer valor es el estado actual, que el widget ya muestra.
                .drop(1)
                .conflate()
                .collect { widget.updateAll(context) }
        }
    }
}
