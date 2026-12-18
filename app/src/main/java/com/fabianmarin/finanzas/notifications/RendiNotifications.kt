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
import com.fabianmarin.finanzas.domain.budget.BudgetAlert
import com.fabianmarin.finanzas.domain.debts.DebtReminder
import com.fabianmarin.finanzas.domain.reminders.Reminder
import com.fabianmarin.finanzas.domain.reminders.ReminderKind
import com.fabianmarin.finanzas.domain.summary.WeeklySummaryComposer
import com.fabianmarin.finanzas.domain.summary.WeeklySummaryMessage
import com.fabianmarin.finanzas.domain.work.WorkReminder
import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.whatsAppIntent

/** Canales y publicación de las notificaciones de Rendi. */
object RendiNotifications {
    const val DEEP_LINK_PAYMENTS = "rendi://pagos"
    const val DEEP_LINK_HOME = "rendi://inicio"
    const val DEEP_LINK_WORK = "rendi://trabajo"
    const val DEEP_LINK_BUDGETS = "rendi://presupuestos"
    const val DEEP_LINK_DEBTS = "rendi://deudas"

    private const val CHANNEL_PAYMENTS = "pagos"
    private const val CHANNEL_PLAN = "plan"
    private const val CHANNEL_WORK = "trabajo"
    private const val CHANNEL_BUDGETS = "presupuestos"
    private const val CHANNEL_DEBTS = "deudas"
    private const val CHANNEL_SUMMARY = "resumen"
    private const val ASK_DAY_ID = 2
    private const val PAYDAY_ID = 3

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
                NotificationChannel(CHANNEL_WORK, "Mi trabajo", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Te pregunta si trabajaste el sábado y te recuerda registrar el pago de la semana."
                },
                NotificationChannel(CHANNEL_BUDGETS, "Presupuestos", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Te avisa cuando llevas el 80% de un presupuesto y si te pasas."
                },
                NotificationChannel(CHANNEL_DEBTS, "Deudas", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Te recuerda cobrar lo que te deben y pagar lo que debes."
                },
                NotificationChannel(CHANNEL_SUMMARY, "Resumen de la semana", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "Cada domingo: lo que entró, lo que gastaste y lo que te quedó."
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

    /** Avisos de "Mi trabajo" con botones para responder sin abrir la app. */
    @SuppressLint("MissingPermission")
    fun showWork(context: Context, reminders: List<WorkReminder>) {
        if (reminders.isEmpty() || !canNotify(context)) return
        val manager = NotificationManagerCompat.from(context)
        reminders.forEach { reminder ->
            val id = when (reminder) {
                is WorkReminder.AskDay -> ASK_DAY_ID
                is WorkReminder.Payday -> PAYDAY_ID
            }
            val builder = NotificationCompat.Builder(context, CHANNEL_WORK)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(ContextCompat.getColor(context, R.color.brand_primary))
                .setContentTitle(reminder.title)
                .setContentText(reminder.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.text))
                .setContentIntent(openApp(context, DEEP_LINK_WORK, id))
                .setAutoCancel(true)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
            when (reminder) {
                is WorkReminder.AskDay -> {
                    val day = reminder.date.toEpochDay()
                    builder.addAction(0, "Sí, trabajé", workAction(context, WorkReminderReceiver.ACTION_DAY_WORKED, id, day))
                    builder.addAction(0, "No", workAction(context, WorkReminderReceiver.ACTION_DAY_OFF, id, day))
                }

                is WorkReminder.Payday -> builder.addAction(
                    0,
                    "Sí, registrar ${MoneyFormatter.format(reminder.amountCents)}",
                    workAction(
                        context,
                        WorkReminderReceiver.ACTION_REGISTER_PAYMENT,
                        id,
                        reminder.weekStart.toEpochDay(),
                        reminder.amountCents,
                    ),
                )
            }
            manager.notify(id, builder.build())
        }
    }

    @SuppressLint("MissingPermission")
    fun showBudgetAlerts(context: Context, alerts: List<BudgetAlert>) {
        if (alerts.isEmpty() || !canNotify(context)) return
        val manager = NotificationManagerCompat.from(context)
        alerts.forEach { alert ->
            manager.notify(
                alert.notificationId,
                simple(context, CHANNEL_BUDGETS, alert.title, alert.text, DEEP_LINK_BUDGETS, alert.notificationId)
                    .setCategory(NotificationCompat.CATEGORY_STATUS)
                    .build(),
            )
        }
    }

    /** Avisos de deudas; las que me deben traen el botón para cobrar por WhatsApp con el mensaje listo. */
    @SuppressLint("MissingPermission")
    fun showDebtReminders(context: Context, reminders: List<Pair<DebtReminder, String?>>) {
        if (reminders.isEmpty() || !canNotify(context)) return
        val manager = NotificationManagerCompat.from(context)
        reminders.forEach { (reminder, message) ->
            val builder = simple(context, CHANNEL_DEBTS, reminder.title, reminder.text, DEEP_LINK_DEBTS, reminder.notificationId)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
            if (message != null) {
                val collect = PendingIntent.getActivity(
                    context,
                    reminder.notificationId,
                    whatsAppIntent(message).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                builder.addAction(0, "Cobrar por WhatsApp", collect)
            }
            manager.notify(reminder.notificationId, builder.build())
        }
    }

    @SuppressLint("MissingPermission")
    fun showWeeklySummary(context: Context, message: WeeklySummaryMessage) {
        if (!canNotify(context)) return
        NotificationManagerCompat.from(context).notify(
            WeeklySummaryComposer.NOTIFICATION_ID,
            simple(context, CHANNEL_SUMMARY, message.title, message.text, DEEP_LINK_HOME, WeeklySummaryComposer.NOTIFICATION_ID)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .build(),
        )
    }

    @Suppress("LongParameterList")
    private fun simple(context: Context, channel: String, title: String, text: String, deepLink: String, id: Int) =
        NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(ContextCompat.getColor(context, R.color.brand_primary))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(context, deepLink, id))
            .setAutoCancel(true)

    private fun workAction(context: Context, action: String, notificationId: Int, epochDay: Long, amountCents: Long = 0): PendingIntent {
        val intent = Intent(context, WorkReminderReceiver::class.java)
            .setAction(action)
            .putExtra(WorkReminderReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            .putExtra(WorkReminderReceiver.EXTRA_EPOCH_DAY, epochDay)
            .putExtra(WorkReminderReceiver.EXTRA_AMOUNT_CENTS, amountCents)
        return PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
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
