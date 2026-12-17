package com.fabianmarin.finanzas.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.components.FilledButton
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.fabianmarin.finanzas.FinanzasApp
import com.fabianmarin.finanzas.MainActivity
import com.fabianmarin.finanzas.domain.widget.WidgetSummary
import com.fabianmarin.finanzas.ui.theme.DarkColors
import com.fabianmarin.finanzas.ui.theme.LightColors
import com.fabianmarin.finanzas.util.MoneyFormatter

/** Widget de la pantalla de inicio: "Hoy puedes gastar" y un botón de gasto rápido. */
class RendiWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = (context.applicationContext as FinanzasApp).container.widgetSummaryLoader.load()
        provideContent {
            GlanceTheme(colors = WidgetColors) { WidgetContent(summary, context) }
        }
    }

    companion object {
        /** Enlace que abre la app directo en el registro rápido. */
        const val QUICK_ADD_URI = "rendi://gasto-rapido"

        private val WidgetColors = ColorProviders(light = LightColors, dark = DarkColors)
    }
}

@Composable
private fun WidgetContent(summary: WidgetSummary, context: Context) {
    val amountColor = if (summary.isNegative) GlanceTheme.colors.error else GlanceTheme.colors.primary
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .padding(16.dp)
            .clickable(actionStartActivity(Intent(context, MainActivity::class.java))),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(summary.title, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp))
        Text(
            MoneyFormatter.formatSignedIfNegative(summary.amountCents),
            style = TextStyle(color = amountColor, fontSize = 26.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Text(summary.subtitle, style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp), maxLines = 2)
        Spacer(GlanceModifier.height(10.dp))
        FilledButton(
            text = "⚡ Gasto rápido",
            onClick = actionStartActivity(
                Intent(Intent.ACTION_VIEW, RendiWidget.QUICK_ADD_URI.toUri(), context, MainActivity::class.java),
            ),
        )
    }
}

class RendiWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RendiWidget()
}
