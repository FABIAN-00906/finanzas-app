package com.fabianmarin.finanzas.domain.work

import com.fabianmarin.finanzas.domain.model.Category
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.payments.ScheduledPayment
import com.fabianmarin.finanzas.domain.recurring.RecurringTransaction
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class UpcomingExpensesTest {

    private val category = Category(1, "Vivienda", "home", 0xFF6366F1, TransactionType.EXPENSE)
    private val from = LocalDate.of(2026, 12, 14)
    private val to = LocalDate.of(2026, 12, 20)

    private fun payment(id: Long, due: LocalDate, recurrence: Recurrence = Recurrence.NONE) =
        ScheduledPayment(id, "Pago $id", 10_000_00, category, due, recurrence, due.dayOfMonth)

    private fun recurring(id: Long, next: LocalDate, type: TransactionType = TransactionType.EXPENSE, active: Boolean = true) =
        RecurringTransaction(id, "Fijo $id", 5_000_00, type, category, 1, Recurrence.WEEKLY, next.dayOfMonth, next, active)

    @Test
    fun `incluye pagos y gastos fijos dentro del rango ordenados por fecha`() {
        val result = UpcomingExpenses.between(
            payments = listOf(payment(1, LocalDate.of(2026, 12, 18)), payment(2, LocalDate.of(2026, 12, 25))),
            recurring = listOf(recurring(3, LocalDate.of(2026, 12, 15))),
            from = from,
            to = to,
        )

        assertEquals(listOf("Fijo 3", "Pago 1"), result.map { it.name })
        assertEquals(15_000_00L, result.sumOf { it.amountCents })
    }

    @Test
    fun `los pagos semanales aparecen cada vez que caen`() {
        val result = UpcomingExpenses.between(
            payments = listOf(payment(1, LocalDate.of(2026, 12, 1), Recurrence.WEEKLY)),
            recurring = emptyList(),
            from = LocalDate.of(2026, 12, 1),
            to = LocalDate.of(2026, 12, 31),
        )
        assertEquals(listOf(1, 8, 15, 22, 29), result.map { it.date.dayOfMonth })
    }

    @Test
    fun `un pago vencido antes del rango no se cuenta`() {
        val result = UpcomingExpenses.between(listOf(payment(1, LocalDate.of(2026, 12, 10))), emptyList(), from, to)
        assertEquals(emptyList<UpcomingExpense>(), result)
    }

    @Test
    fun `ignora ingresos fijos y fijos pausados`() {
        val result = UpcomingExpenses.between(
            payments = emptyList(),
            recurring = listOf(
                recurring(1, from, TransactionType.INCOME),
                recurring(2, from, active = false),
            ),
            from = from,
            to = to,
        )
        assertEquals(emptyList<UpcomingExpense>(), result)
    }

    @Test
    fun `totales de gastos del periodo`() {
        val expenses = PeriodExpenses(
            spentCents = 30_000_00,
            upcoming = UpcomingExpenses.between(listOf(payment(1, from)), emptyList(), from, to),
        )
        assertEquals(10_000_00L, expenses.upcomingCents)
        assertEquals(40_000_00L, expenses.totalCents)
    }
}
