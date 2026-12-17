package com.fabianmarin.finanzas.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.fabianmarin.finanzas.MainActivity
import com.fabianmarin.finanzas.R
import com.fabianmarin.finanzas.domain.reminders.Reminder
import com.fabianmarin.finanzas.domain.reminders.ReminderKind

/** Canales y publicación de las notificaciones de Rendi. */
object RendiNotifications {
    const val DEEP_LINK_PAYMENTS = "rendi://pagos"
    const val DEEP_LINK_HOME = "rendi://inicio"

    private const val CHANNEL_PAYMENTS = "pagos"
    private const val CHANNEL_PLAN = "plan"

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_PAYMENTS, "Pagos por vencer", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Te avisa el día antes y el día en que vence un pago de tu agenda."
                },
                NotificationChannel(CHANNEL_PLAN, "Plan de gastos", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Te avisa si vas rápido con la plata que tiene que rendir."
                },
            ),
        )
    }

    /** true si el sistema permite publicar notificaciones (en Android 13+ requiere permiso). */
    fun canNotify(context: Context): Boolean {
        val permissionGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return permissionGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    // El permiso se verifica en canNotify() antes de publicar.
    @SuppressLint("MissingPermission")
    fun show(context: Context, reminders: List<Reminder>) {
        if (reminders.isEmpty() || !canNotify(context)) return
        val manager = NotificationManagerCompat.from(context)
        reminders.forEach { reminder ->
            val isPayment = reminder.kind == ReminderKind.PAYMENT
            val notification = NotificationCompat.Builder(context, if (isPayment) CHANNEL_PAYMENTS else CHANNEL_PLAN)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.brand_primary))
                .setContentTitle(reminder.title)
                .setContentText(reminder.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.text))
                .setContentIntent(openApp(context, if (isPayment) DEEP_LINK_PAYMENTS else DEEP_LINK_HOME, reminder.id))
                .setAutoCancel(true)
                .setCategory(if (isPayment) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_STATUS)
                .build()
            manager.notify(reminder.id, notification)
        }
    }

    private fun openApp(context: Context, deepLink: String, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, deepLink.toUri(), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
