package com.fabianmarin.finanzas.domain.statistics

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpendingCalendarTest {

    private val category = Category(1, "Mercado", "cart", 0, TransactionType.EXPENSE)
    private val december = YearMonth.of(2026, 12)

    private fun tx(day: Int, cents: Long, type: TransactionType = TransactionType.EXPENSE, month: YearMonth = december) =
        Transaction(day.toLong(), cents, type, category, "", month.atDay(day))

    @Test
    fun `cada dia del mes tiene su casilla y la semana empieza en lunes`() {
        val calendar = SpendingCalendarCalculator.compute(emptyList(), december)
        assertEquals(31, calendar.days.size)
        // El 1 de diciembre de 2026 es martes: una casilla vacía antes.
        assertEquals(1, calendar.leadingBlanks)
        assertEquals(31, calendar.daysWithoutSpending)
        assertNull(calendar.maxDay)
    }

    @Test
    fun `suma los gastos del dia y calcula la intensidad frente al dia mas caro`() {
        val calendar = SpendingCalendarCalculator.compute(
            listOf(tx(5, 20_000_00), tx(5, 30_000_00), tx(10, 25_000_00), tx(10, 1_000_000_00, TransactionType.INCOME)),
            december,
        )
        val fifth = calendar.days[4]
        assertEquals(50_000_00L, fifth.expenseCents)
        assertEquals(2, fifth.count)
        assertEquals(1f, fifth.intensity)
        assertEquals(0.5f, calendar.days[9].intensity)
        assertEquals(LocalDate.of(2026, 12, 5), calendar.maxDay?.date)
        assertEquals(29, calendar.daysWithoutSpending)
    }

    @Test
    fun `ignora movimientos de otros meses`() {
        val calendar = SpendingCalendarCalculator.compute(listOf(tx(3, 10_000_00, month = december.minusMonths(1))), december)
        assertEquals(0L, calendar.days.sumOf { it.expenseCents })
    }

    @Test
    fun `un mes que empieza en lunes no tiene casillas vacias`() {
        assertEquals(0, SpendingCalendarCalculator.compute(emptyList(), YearMonth.of(2026, 6)).leadingBlanks)
    }
}
