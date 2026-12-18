package com.fabianmarin.finanzas.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import androidx.glance.appwidget.updateAll
import com.fabianmarin.finanzas.di.AppEntryPoint
import com.fabianmarin.finanzas.domain.work.DayMark
import com.fabianmarin.finanzas.widget.WorkWidget
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Responde los botones de las notificaciones de "Mi trabajo" sin abrir la app. */
class WorkReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val dependencies = AppEntryPoint.from(context)
        val work = dependencies.workRepository()
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0)
        val pending = goAsync()
        dependencies.applicationScope().launch {
            try {
                when (intent.action) {
                    ACTION_DAY_WORKED, ACTION_DAY_OFF -> work.setMark(
                        LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_EPOCH_DAY, 0)),
                        DayMark(worked = intent.action == ACTION_DAY_WORKED),
                    )

                    ACTION_REGISTER_PAYMENT -> work.registerPayment(
                        weekStart = LocalDate.ofEpochDay(intent.getLongExtra(EXTRA_EPOCH_DAY, 0)),
                        amountCents = intent.getLongExtra(EXTRA_AMOUNT_CENTS, 0),
                        paidOn = LocalDate.now(),
                    )
                }
                NotificationManagerCompat.from(context).cancel(notificationId)
                // El widget de Mi trabajo muestra lo mismo: se redibuja aunque la app esté cerrada.
                WorkWidget().updateAll(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_DAY_WORKED = "com.fabianmarin.finanzas.action.DIA_TRABAJADO"
        const val ACTION_DAY_OFF = "com.fabianmarin.finanzas.action.DIA_LIBRE"
        const val ACTION_REGISTER_PAYMENT = "com.fabianmarin.finanzas.action.REGISTRAR_PAGO"
        const val EXTRA_EPOCH_DAY = "epoch_day"
        const val EXTRA_AMOUNT_CENTS = "amount_cents"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }
}
