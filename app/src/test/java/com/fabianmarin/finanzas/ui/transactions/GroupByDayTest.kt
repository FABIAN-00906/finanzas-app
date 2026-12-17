package com.fabianmarin.finanzas.ui.transactions

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.Transaction
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupByDayTest {

    private val food = Category(1, "Alimentación", "restaurant", 0xFFF59E0B, TransactionType.EXPENSE)
    private val salary = Category(2, "Salario", "payments", 0xFF16A34A, TransactionType.INCOME)

    private fun transaction(id: Long, cents: Long, category: Category, date: LocalDate) =
        Transaction(id, cents, category.type, category, "", date)

    @Test
    fun `agrupa por dia en orden descendente y calcula el neto`() {
        val day1 = LocalDate.of(2026, 12, 1)
        val day2 = LocalDate.of(2026, 12, 15)
        val groups = TransactionsViewModel.groupByDay(
            listOf(
                transaction(1, 300_000_00, salary, day1),
                transaction(2, 20_000_00, food, day1),
                transaction(3, 15_000_00, food, day2),
            ),
        )

        assertEquals(listOf(day2, day1), groups.map { it.date })
        assertEquals(-15_000_00L, groups[0].netCents)
        assertEquals(280_000_00L, groups[1].netCents)
    }
}
