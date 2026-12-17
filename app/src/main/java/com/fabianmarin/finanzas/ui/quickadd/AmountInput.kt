package com.fabianmarin.finanzas.ui.quickadd

/** Tecla del teclado numérico del registro rápido. */
sealed interface AmountKey {
    data class Digit(val value: Int) : AmountKey {
        init {
            require(value in 0..9)
        }
    }

    data object Decimal : AmountKey

    data object Delete : AmountKey

    data object Clear : AmountKey
}

/**
 * Reglas del monto que se escribe con el teclado propio: sin ceros a la izquierda,
 * una sola coma, máximo dos decimales y un tope de dígitos para no desbordar.
 * El texto usa coma decimal y sin puntos de miles, el mismo formato que entiende MoneyFormatter.
 */
object AmountInput {
    const val MAX_INTEGER_DIGITS = 12
    private const val MAX_DECIMALS = 2

    fun apply(current: String, key: AmountKey): String = when (key) {
        AmountKey.Clear -> ""

        AmountKey.Delete -> current.dropLast(1)

        AmountKey.Decimal -> when {
            ',' in current -> current
            current.isEmpty() -> "0,"
            else -> "$current,"
        }

        is AmountKey.Digit -> appendDigit(current, key.value)
    }

    private fun appendDigit(current: String, digit: Int): String {
        val commaIndex = current.indexOf(',')
        return when {
            commaIndex >= 0 && current.length - commaIndex - 1 >= MAX_DECIMALS -> current
            commaIndex < 0 && current == "0" -> digit.toString()
            commaIndex < 0 && current.length >= MAX_INTEGER_DIGITS -> current
            else -> current + digit
        }
    }

    /** Texto para mostrar con puntos de miles: "1234567,5" -> "1.234.567,5". */
    fun display(text: String): String {
        if (text.isEmpty()) return "0"
        val integer = text.substringBefore(',')
        val grouped = integer.reversed().chunked(3).joinToString(".").reversed()
        return if (',' in text) grouped + "," + text.substringAfter(',') else grouped
    }
}
