package com.fabianmarin.finanzas.widget

import com.fabianmarin.finanzas.data.repository.WorkRepository
import com.fabianmarin.finanzas.domain.widget.WorkWidgetComposer
import com.fabianmarin.finanzas.domain.widget.WorkWidgetSummary
import com.fabianmarin.finanzas.domain.work.WorkCalendar
import com.fabianmarin.finanzas.util.MoneyFormatter
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first

/** Reúne los datos del widget de "Mi trabajo": la semana actual y el día de hoy. */
@Singleton
class WorkWidgetLoader @Inject constructor(private val workRepository: WorkRepository) {

    suspend fun load(today: LocalDate = LocalDate.now()): WorkWidgetSummary {
        val weekStart = WorkCalendar.weekStartOf(today)
        val profile = workRepository.observeProfile().first()
        val week = profile?.let {
            val marks = workRepository.observeMarks(weekStart, weekStart.plusDays(6)).first()
            WorkCalendar.week(weekStart, it.settings, marks, today)
        }
        return WorkWidgetComposer.compose(week, today, MoneyFormatter::format)
    }

    /** Emite cada vez que cambia algo que el widget muestra. */
    fun changes(today: LocalDate = LocalDate.now()): Flow<Any> {
        val weekStart = WorkCalendar.weekStartOf(today)
        return combine(
            workRepository.observeProfile(),
            workRepository.observeMarks(weekStart, weekStart.plusDays(6)),
        ) { profile, marks -> profile to marks }
    }
}
