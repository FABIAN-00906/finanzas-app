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
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.components.FilledButton
import androidx.glance.appwidget.components.OutlineButton
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.defaultWeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.fabianmarin.finanzas.MainActivity
import com.fabianmarin.finanzas.di.AppEntryPoint
import com.fabianmarin.finanzas.domain.widget.TodayAction
import com.fabianmarin.finanzas.domain.widget.WorkWidgetSummary
import com.fabianmarin.finanzas.domain.work.DayMark
import com.fabianmarin.finanzas.notifications.RendiNotifications
import com.fabianmarin.finanzas.ui.theme.DarkColors
import com.fabianmarin.finanzas.ui.theme.LightColors
import com.fabianmarin.finanzas.util.MoneyFormatter
import java.time.LocalDate

/** Widget de "Mi trabajo": lo de la semana y "¿Trabajaste hoy?" sin abrir la app. */
class WorkWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = AppEntryPoint.from(context).workWidgetLoader().load()
        provideContent {
            GlanceTheme(colors = WidgetColors) { WorkWidgetContent(summary, context) }
        }
    }

    companion object {
        private val WidgetColors = ColorProviders(light = LightColors, dark = DarkColors)
    }
}

@Composable
private fun WorkWidgetContent(summary: WorkWidgetSummary, context: Context) {
    val openWork =
        actionStartActivity(Intent(Intent.ACTION_VIEW, RendiNotifications.DEEP_LINK_WORK.toUri(), context, MainActivity::class.java))
    val muted = GlanceTheme.colors.onSurfaceVariant
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(GlanceTheme.colors.widgetBackground)
            .padding(16.dp)
            .clickable(openWork),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("💼 " + summary.title, style = TextStyle(color = muted, fontSize = 13.sp), maxLines = 1)
        if (!summary.isConfigured) {
            Text(summary.subtitle, style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 14.sp), maxLines = 3)
            Spacer(GlanceModifier.height(10.dp))
            FilledButton(text = "Configurar", onClick = openWork)
            return@Column
        }
        Text(
            MoneyFormatter.format(summary.amountCents),
            style = TextStyle(color = GlanceTheme.colors.primary, fontSize = 26.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Text(summary.subtitle, style = TextStyle(color = muted, fontSize = 12.sp), maxLines = 1)
        if (summary.todayLine.isNotEmpty()) {
            Spacer(GlanceModifier.height(8.dp))
            Text(
                summary.todayLine,
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                maxLines = 2,
            )
        }
        val epochDay = summary.today.toEpochDay()
        when (summary.todayAction) {
            TodayAction.ASK -> {
                Spacer(GlanceModifier.height(8.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    FilledButton(
                        text = "Sí trabajé",
                        onClick = markToday(epochDay, worked = true),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                    Spacer(GlanceModifier.width(8.dp))
                    OutlineButton(
                        text = "No",
                        contentColor = GlanceTheme.colors.primary,
                        onClick = markToday(epochDay, worked = false),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }

            TodayAction.OFFER_DAY_OFF -> {
                Spacer(GlanceModifier.height(8.dp))
                OutlineButton(
                    text = "Hoy no trabajé",
                    contentColor = GlanceTheme.colors.primary,
                    onClick = markToday(epochDay, worked = false),
                )
            }

            TodayAction.NONE -> Unit
        }
    }
}

private fun markToday(epochDay: Long, worked: Boolean) = actionRunCallback<MarkTodayAction>(
    actionParametersOf(MarkTodayAction.EpochDay to epochDay, MarkTodayAction.Worked to worked),
)

/** Guarda lo que se tocó en el widget y lo redibuja. */
class MarkTodayAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val epochDay = parameters[EpochDay] ?: return
        val worked = parameters[Worked] ?: return
        AppEntryPoint.from(context).workRepository().setMark(LocalDate.ofEpochDay(epochDay), DayMark(worked))
        WorkWidget().updateAll(context)
    }

    companion object {
        val EpochDay = ActionParameters.Key<Long>("epoch_day")
        val Worked = ActionParameters.Key<Boolean>("worked")
    }
}

class WorkWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WorkWidget()
}
