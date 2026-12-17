package com.fabianmarin.finanzas.data.backup

import com.fabianmarin.finanzas.data.local.entity.CsvTransactionRow
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/**
 * Arma un CSV que Excel abre bien en español: separador ";", coma decimal y BOM UTF-8
 * para que las tildes se vean correctas.
 */
object TransactionsCsv {
    private const val BOM = "\uFEFF"
    private const val SEPARATOR = ";"
    private val DateFormat: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val Header = listOf("Fecha", "Tipo", "Categoría", "Cuenta", "Valor", "Nota")

    fun build(rows: List<CsvTransactionRow>): String = buildString {
        append(BOM)
        appendLine(Header.joinToString(SEPARATOR))
        rows.forEach { row ->
            val signed = if (row.type == TransactionType.EXPENSE) -row.amountCents else row.amountCents
            val line = listOf(
                LocalDate.ofEpochDay(row.epochDay).format(DateFormat),
                if (row.type == TransactionType.EXPENSE) "Gasto" else "Ingreso",
                row.categoryName,
                row.accountName,
                formatAmount(signed),
                row.note,
            )
            appendLine(line.joinToString(SEPARATOR, transform = ::escape))
        }
    }

    /** Centavos a texto con coma decimal y sin separador de miles: -1234567 -> "-12345,67". */
    internal fun formatAmount(cents: Long): String {
        val sign = if (cents < 0) "-" else ""
        val abs = abs(cents)
        return "$sign${abs / 100},${(abs % 100).toString().padStart(2, '0')}"
    }

    /** Pone comillas si el campo tiene separador, comillas o saltos de línea. */
    internal fun escape(field: String): String =
        if (field.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) "\"" + field.replace("\"", "\"\"") + "\"" else field
}
