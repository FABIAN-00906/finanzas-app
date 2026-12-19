package com.fabianmarin.finanzas.domain.summary

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.work.PayCycle
import com.fabianmarin.finanzas.domain.work.UpcomingExpense
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WeekBalanceTest {

    private val saturday = LocalDate.of(2026, 12, 19)
    private val cycle = PayCycle(saturday, saturday.plusDays(6))
    private val category = Category(1, "Vivienda", "home", 0xFF6366F1, TransactionType.EXPENSE)
    private val rent = UpcomingExpense("Arriendo", 190_000_00, saturday.plusDays(2), category, UpcomingExpense.Source.PAYMENT)

    @Test
    fun `lo libre suma lo que sobro de antes y aparta lo agendado`() {
        val week = WeekBalance(
            cycle,
            carriedOverCents = 50_000_00,
            incomeCents = 400_000_00,
            spentCents = 60_000_00,
            reserved = listOf(ReservedExpense(rent, rent.amountCents)),
        )

        assertEquals(190_000_00L, week.reservedCents)
        assertEquals(200_000_00L, week.leftoverCents)
    }

    @Test
    fun `si todavia no pagan no cuenta plata que no se tiene`() {
        val week = WeekBalance(
            cycle,
            carriedOverCents = 100_000_00,
            incomeCents = 0,
            spentCents = 0,
            reserved = listOf(ReservedExpense(rent, rent.amountCents)),
        )

        assertEquals(-90_000_00L, week.leftoverCents)
    }
}
