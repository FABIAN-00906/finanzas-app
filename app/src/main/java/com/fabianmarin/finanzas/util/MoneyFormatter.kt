package com.fabianmarin.finanzas.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import kotlin.math.abs

/** Utilidades para mostrar y leer montos en pesos colombianos. Los montos se manejan en centavos. */
object MoneyFormatter {

    private fun currencyFormat(fractionDigits: Int): NumberFormat =
        NumberFormat.getCurrencyInstance(SpanishLocale).apply {
            minimumFractionDigits = fractionDigits
            maximumFractionDigits = fractionDigits
        }

    /** 1234500 centavos -> "$ 12.345". Se muestran decimales solo si el monto los tiene. */
    fun format(cents: Long): String {
        val hasDecimals = cents % 100 != 0L
        val value = BigDecimal.valueOf(cents).movePointLeft(2)
        return currencyFormat(if (hasDecimals) 2 else 0).format(value).normalizeSpaces()
    }

    /** Monto con signo explícito: "+$ 50.000" o "-$ 20.000". */
    fun formatSigned(cents: Long, positive: Boolean): String = (if (positive) "+" else "-") + format(abs(cents))

    /** Monto con "-" solo cuando es negativo: "$ 50.000" o "-$ 20.000". */
    fun formatSignedIfNegative(cents: Long): String = (if (cents < 0) "-" else "") + format(abs(cents))

    /** Formato abreviado para gráficos: "$ 1,2 M", "$ 850 mil". */
    fun formatCompact(cents: Long): String {
        val pesos = abs(cents) / 100.0
        val sign = if (cents < 0) "-" else ""
        val text = when {
            pesos >= 1_000_000_000 -> "${trim(pesos / 1_000_000_000)} mil M"
            pesos >= 1_000_000 -> "${trim(pesos / 1_000_000)} M"
            pesos >= 1_000 -> "${trim(pesos / 1_000)} mil"
            else -> trim(pesos)
        }
        return "$sign$ $text"
    }

    private fun trim(value: Double): String {
        val rounded = BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).stripTrailingZeros()
        return rounded.toPlainString().replace('.', ',')
    }

    /**
     * Convierte el texto escrito por el usuario a centavos. Acepta "25000", "25.000", "25000,50" o "25000.50".
     * Devuelve null si el texto no es un monto válido o es cero.
     */
    fun parseToCents(input: String): Long? {
        val clean = input.trim().replace(" ", "").replace("$", "")
        if (clean.isEmpty()) return null
        val normalized = when {
            // "25.000,50" -> separador de miles "." y decimal ","
            clean.contains(',') -> clean.replace(".", "").replace(',', '.')
            // "25.000" (grupos de 3 dígitos) -> separador de miles
            THOUSANDS_PATTERN.matches(clean) -> clean.replace(".", "")
            else -> clean
        }
        val value = normalized.toBigDecimalOrNull() ?: return null
        if (value.signum() <= 0 || value.scale() > 2) return null
        return value.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
    }

    /** Texto editable a partir de centavos: 2550000 -> "25500", 2550050 -> "25500,5". */
    fun toEditableText(cents: Long): String =
        BigDecimal.valueOf(cents).movePointLeft(2).stripTrailingZeros().toPlainString().replace('.', ',')

    private val THOUSANDS_PATTERN = Regex("""^\d{1,3}(\.\d{3})+$""")

    private fun String.normalizeSpaces() = replace('\u00A0', ' ').replace('\u202F', ' ')
}
