package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.ScheduledPaymentRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Pruebas de la agenda de pagos contra una base de datos real en memoria. */
@RunWith(AndroidJUnit4::class)
class ScheduledPaymentRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var transactions: TransactionRepository
    private lateinit var payments: ScheduledPaymentRepository
    private lateinit var accounts: AccountRepository
    private var categoryId = 0L
    private val today = LocalDate.of(2026, 12, 17)

    @Before
    fun setUp() = runTest {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        transactions = TransactionRepository(database.transactionDao())
        accounts = AccountRepository(database.accountDao())
        accounts.ensureDefault()
        payments = ScheduledPaymentRepository(database, transactions, accounts)
        val categories = CategoryRepository(database.categoryDao())
        categories.ensureDefaults()
        categoryId = categories.observeByType(TransactionType.EXPENSE).first().first().id
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun pagarUnPagoMensualLoPasaAlMesSiguienteYRegistraElGasto() = runTest {
        payments.save(null, "Arriendo", 1_200_000_00, categoryId, LocalDate.of(2026, 12, 31), Recurrence.MONTHLY)
        val payment = payments.observePending().first().single()

        payments.markPaid(payment, registerExpense = true, today = today)

        val updated = payments.observePending().first().single()
        assertEquals(LocalDate.of(2027, 1, 31), updated.dueDate)
        val expenses = transactions.observeMonth(YearMonth.from(today)).first()
        assertEquals(1_200_000_00L, expenses.single().amountCents)
        assertEquals("Arriendo", expenses.single().note)
        assertEquals(-1_200_000_00L, accounts.observeTotalBalance().first())
    }

    @Test
    fun pagarUnPagoDeUnaVezLoSacaDeLaAgendaSinRegistrarGasto() = runTest {
        payments.save(null, "Matrícula", 900_000_00, categoryId, today, Recurrence.NONE)
        val payment = payments.observePending().first().single()

        payments.markPaid(payment, registerExpense = false, today = today)

        assertTrue(payments.observePending().first().isEmpty())
        assertEquals(0L, accounts.observeTotalBalance().first())
    }

    @Test
    fun deshacerElPagoVuelveALaFechaAnteriorYBorraElGasto() = runTest {
        payments.save(null, "Internet", 90_000_00, categoryId, LocalDate.of(2026, 12, 20), Recurrence.MONTHLY)
        val payment = payments.observePending().first().single()

        val undo = requireNotNull(payments.markPaid(payment, registerExpense = true, today = today))
        undo.undo()

        assertEquals(LocalDate.of(2026, 12, 20), payments.observePending().first().single().dueDate)
        assertTrue(transactions.observeMonth(YearMonth.from(today)).first().isEmpty())
        assertEquals(0L, accounts.observeTotalBalance().first())
    }

    @Test
    fun deshacerUnMovimientoBorradoLoRestauraIgual() = runTest {
        val id = transactions.save(null, 45_000_00, TransactionType.EXPENSE, categoryId, "Mercado", today, accounts.defaultAccountId())
        val original = transactions.getById(id)

        val undo = requireNotNull(transactions.delete(id))
        assertTrue(transactions.observeMonth(YearMonth.from(today)).first().isEmpty())
        undo.undo()

        assertEquals(original, transactions.getById(id))
    }

    @Test
    fun soloSeConsultanLosPagosQueVencenHastaLaFecha() = runTest {
        payments.save(null, "Internet", 90_000_00, categoryId, today, Recurrence.MONTHLY)
        payments.save(null, "Seguro", 150_000_00, categoryId, today.plusDays(10), Recurrence.NONE)

        val dueSoon = payments.getPendingUntil(today.plusDays(1))

        assertEquals(listOf("Internet"), dueSoon.map { it.name })
    }
}
