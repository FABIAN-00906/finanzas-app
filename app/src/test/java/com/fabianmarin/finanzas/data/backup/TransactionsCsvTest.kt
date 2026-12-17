package com.fabianmarin.finanzas.data.backup

import com.fabianmarin.finanzas.data.local.entity.CsvTransactionRow
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionsCsvTest {

    private fun row(type: TransactionType, cents: Long, note: String = "") = CsvTransactionRow(
        epochDay = LocalDate.of(2026, 12, 17).toEpochDay(),
        type = type,
        amountCents = cents,
        note = note,
        categoryName = "Mercado",
        accountName = "Nequi",
    )

    @Test
    fun `empieza con BOM y encabezado en español`() {
        val csv = TransactionsCsv.build(emptyList())
        assertTrue(csv.startsWith("\uFEFF"))
        assertEquals("Fecha;Tipo;Categoría;Cuenta;Valor;Nota", csv.removePrefix("\uFEFF").lines().first())
    }

    @Test
    fun `los gastos van en negativo con coma decimal`() {
        val lines = TransactionsCsv.build(
            listOf(row(TransactionType.EXPENSE, 4_500_050), row(TransactionType.INCOME, 200_000_00, "Quincena")),
        ).lines()
        assertEquals("2026-12-17;Gasto;Mercado;Nequi;-45000,50;", lines[1])
        assertEquals("2026-12-17;Ingreso;Mercado;Nequi;200000,00;Quincena", lines[2])
    }

    @Test
    fun `las notas con punto y coma o comillas se escapan`() {
        val line = TransactionsCsv.build(listOf(row(TransactionType.EXPENSE, 100, "Pan; leche \"light\""))).lines()[1]
        assertEquals("2026-12-17;Gasto;Mercado;Nequi;-1,00;\"Pan; leche \"\"light\"\"\"", line)
    }

    @Test
    fun `montos pequenos conservan los ceros`() {
        assertEquals("0,05", TransactionsCsv.formatAmount(5))
        assertEquals("-0,99", TransactionsCsv.formatAmount(-99))
    }
}
