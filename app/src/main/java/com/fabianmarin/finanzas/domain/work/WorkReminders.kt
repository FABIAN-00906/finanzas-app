package com.fabianmarin.finanzas.domain.work

import com.fabianmarin.finanzas.util.MoneyFormatter
import com.fabianmarin.finanzas.util.weekRangeLabel
import java.time.DayOfWeek
import java.time.LocalDate

/** Avisos de "Mi trabajo", armados sin depender de Android para poder probarlos. */
sealed interface WorkReminder {
    val title: String
    val text: String

    /** El sábado (u otro día libre) todavía no se ha respondido. */
    data class AskDay(val date: LocalDate, val amountCents: Long) : WorkReminder {
        override val title = "¿Trabajaste hoy?"
        override val text = "Si fuiste a trabajar te sumo ${MoneyFormatter.format(amountCents)} a la semana."
    }

    /** Es el día de pago y la semana tiene plata pendiente de registrar. */
    data class Payday(val weekStart: LocalDate, val amountCents: Long) : WorkReminder {
        override val title = "¿Ya te pagaron?"
        override val text = "Por la semana del ${weekStart.weekRangeLabel()} te tocan ${MoneyFormatter.format(amountCents)}. " +
            "Regístralo como ingreso con un toque."
    }
}

object WorkReminderComposer {
    /**
     * @param today día de hoy en el calendario de trabajo.
     * @param paidWeek semana que se paga hoy según [WorkCalendar.weekPaidOn].
     * @param paidWeekIsPaid si esa semana ya tiene su pago registrado.
     */
    fun compose(profile: WorkProfile?, today: WorkDay, paidWeek: WorkPeriod, paidWeekIsPaid: Boolean): List<WorkReminder> {
        if (profile == null || !profile.settings.isConfigured || !profile.reminders) return emptyList()
        val askDay = WorkReminder.AskDay(today.date, profile.settings.dailyRateCents)
            .takeIf { today.date.dayOfWeek == DayOfWeek.SATURDAY && today.isUnansweredOptional }
        val payday = WorkReminder.Payday(paidWeek.start, paidWeek.totalCents)
            .takeIf { profile.payDay == today.date.dayOfWeek && !paidWeekIsPaid && paidWeek.totalCents > 0 }
        return listOfNotNull(askDay, payday)
    }
}
