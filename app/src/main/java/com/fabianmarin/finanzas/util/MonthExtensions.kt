package com.fabianmarin.finanzas.util

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

val SpanishLocale: Locale = Locale.forLanguageTag("es-CO")

/** Representación numérica yyyyMM usada en la base de datos (p. ej. 202612). */
fun YearMonth.toKey(): Int = year * 100 + monthValue

fun yearMonthFromKey(key: Int): YearMonth = YearMonth.of(key / 100, key % 100)

/** Rango [primer día, último día] del mes expresado en epoch days. */
fun YearMonth.epochDayRange(): LongRange = atDay(1).toEpochDay()..atEndOfMonth().toEpochDay()

/** "Diciembre 2026" */
fun YearMonth.displayName(): String =
    month.getDisplayName(TextStyle.FULL, SpanishLocale).replaceFirstChar { it.titlecase(SpanishLocale) } + " $year"

/** "Dic" */
fun YearMonth.shortName(): String =
    month.getDisplayName(TextStyle.SHORT, SpanishLocale).trimEnd('.').replaceFirstChar { it.titlecase(SpanishLocale) }

/** "Hoy", "Ayer" o "Lunes, 14 de diciembre". */
fun LocalDate.friendlyName(today: LocalDate = LocalDate.now()): String = when (this) {
    today -> "Hoy"

    today.minusDays(1) -> "Ayer"

    else -> {
        val dayName = dayOfWeek.getDisplayName(TextStyle.FULL, SpanishLocale)
            .replaceFirstChar { it.titlecase(SpanishLocale) }
        val monthName = month.getDisplayName(TextStyle.FULL, SpanishLocale)
        val yearSuffix = if (year != today.year) " de $year" else ""
        "$dayName, $dayOfMonth de $monthName$yearSuffix"
    }
}
