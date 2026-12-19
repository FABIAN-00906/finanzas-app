package com.fabianmarin.finanzas.domain.summary

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.work.PayCycle
import com.fabianmarin.finanzas.domain.work.UpcomingExpense
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ReserveSplitterTest {

    private val category = Category(1, "Vivienda", "home", 0xFF6366F1, TransactionType.EXPENSE)
    private val saturday = LocalDate.of(2026, 12, 19)

    private fun cycle(week: Int) = PayCycle(saturday.plusWeeks(week.toLong()), saturday.plusWeeks(week.toLong()).plusDays(6))

    private fun expense(amount: Long, date: LocalDate) = UpcomingExpense("Pago", amount, date, category, UpcomingExpense.Source.PAYMENT)

    @Test
    fun `un gasto de la semana que viene se reparte entre los dos pagos`() {
        // Esta semana se ganan 400 y la que sigue 400; el gasto de 100 vence la semana que viene: 50 y 50.
        val pays = listOf(ExpectedPay(cycle(0), 400_000_00), ExpectedPay(cycle(1), 400_000_00))

        val result = ReserveSplitter.split(listOf(expense(100_000_00, saturday.plusDays(9))), pays)

        assertEquals(50_000_00L, result.single().thisWeekCents)
        assertEquals(50_000_00L, result.single().laterCents)
    }

    @Test
    fun `lo que vence antes del proximo pago sale completo de este`() {
        val pays = listOf(ExpectedPay(cycle(0), 400_000_00), ExpectedPay(cycle(1), 400_000_00))

        val result = ReserveSplitter.split(listOf(expense(100_000_00, saturday.plusDays(2))), pays)

        assertEquals(100_000_00L, result.single().thisWeekCents)
    }

    @Test
    fun `se reparte segun lo que se gana en cada semana`() {
        // Semana con festivo: se ganan 320 en vez de 400.
        val pays = listOf(
            ExpectedPay(cycle(0), 400_000_00),
            ExpectedPay(cycle(1), 320_000_00),
            ExpectedPay(cycle(2), 400_000_00),
        )

        val result = ReserveSplitter.split(listOf(expense(112_000_00, saturday.plusDays(15))), pays)

        // 112.000 × 320 / 1.120 = 32.000 y 112.000 × 400 / 1.120 = 40.000 para los pagos siguientes.
        assertEquals(40_000_00L, result.single().thisWeekCents)
        assertEquals(72_000_00L, result.single().laterCents)
    }

    @Test
    fun `sin saber cuanto se gana se reparte por partes iguales y redondeado`() {
        val pays = listOf(ExpectedPay(cycle(0), 0), ExpectedPay(cycle(1), 0), ExpectedPay(cycle(2), 0))

        val result = ReserveSplitter.split(listOf(expense(100_000_00, saturday.plusDays(20))), pays)

        // 33.333,33 se redondea a 33.300 para cada pago siguiente; este aparta lo demás.
        assertEquals(33_400_00L, result.single().thisWeekCents)
        assertEquals(66_600_00L, result.single().laterCents)
    }
}
