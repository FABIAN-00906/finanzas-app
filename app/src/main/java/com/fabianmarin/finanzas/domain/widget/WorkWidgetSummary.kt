package com.fabianmarin.finanzas.domain.widget

import com.fabianmarin.finanzas.domain.work.WorkDay
import com.fabianmarin.finanzas.domain.work.WorkDayStatus
import com.fabianmarin.finanzas.domain.work.WorkPeriod
import java.time.LocalDate

/** Qué se le pregunta u ofrece hoy en el widget de "Mi trabajo". */
enum class TodayAction {
    /** Hoy no cuenta y no se ha dicho nada (sábado o festivo): "¿Trabajaste hoy?" con Sí / No. */
    ASK,

    /** Hoy cuenta solo porque es día normal: se ofrece "No trabajé". */
    OFFER_DAY_OFF,

    /** Ya se dijo algo de hoy: no hay botones. */
    NONE,
}

/** Lo que muestra el widget de "Mi trabajo". */
data class WorkWidgetSummary(
    val isConfigured: Boolean,
    val title: String,
    val amountCents: Long,
    val subtitle: String,
    val todayLine: String,
    val today: LocalDate,
    val todayAction: TodayAction,
)

object WorkWidgetComposer {

    /**
     * Arma el widget con la semana de [week] y el día [today]. Sin [week] es porque no se ha configurado.
     * [formatMoney] llega como parámetro para que la regla no dependa del formato regional.
     */
    fun compose(week: WorkPeriod?, today: LocalDate, formatMoney: (Long) -> String): WorkWidgetSummary {
        if (week == null) {
            return WorkWidgetSummary(
                isConfigured = false,
                title = "Mi trabajo",
                amountCents = 0,
                subtitle = "Dime cuánto te pagan por día y te digo cuánto llevas.",
                todayLine = "",
                today = today,
                todayAction = TodayAction.NONE,
            )
        }
        val day = week.days.firstOrNull { it.date == today }
        val finished = week.projectedCents == 0L
        return WorkWidgetSummary(
            isConfigured = true,
            title = if (finished) "Esta semana te hiciste" else "Esta semana te vas a hacer",
            amountCents = week.totalCents,
            subtitle = when {
                finished || week.earnedCents == 0L -> daysText(week.totalDays)
                else -> "Llevas ${formatMoney(week.earnedCents)} · faltan ${formatMoney(week.projectedCents)}"
            },
            todayLine = day?.let { todayLine(it, formatMoney) }.orEmpty(),
            today = today,
            todayAction = day?.let(::actionFor) ?: TodayAction.NONE,
        )
    }

    private fun actionFor(day: WorkDay): TodayAction = when {
        day.mark != null -> TodayAction.NONE
        day.status.counts -> TodayAction.OFFER_DAY_OFF
        else -> TodayAction.ASK
    }

    private fun todayLine(day: WorkDay, formatMoney: (Long) -> String): String = when (day.status) {
        WorkDayStatus.WORKED, WorkDayStatus.PLANNED -> if (day.mark != null) {
            "Hoy trabajaste: ${formatMoney(day.amountCents)}"
        } else {
            "Hoy suma ${formatMoney(day.amountCents)}"
        }

        WorkDayStatus.MISSED -> "Hoy no trabajaste"

        WorkDayStatus.HOLIDAY -> "Hoy es festivo (${day.holiday?.name}). ¿Trabajaste?"

        WorkDayStatus.OFF -> if (day.mark == null) "¿Trabajaste hoy?" else "Hoy descansas"
    }

    private fun daysText(count: Int) = if (count == 1) "1 día" else "$count días"
}
