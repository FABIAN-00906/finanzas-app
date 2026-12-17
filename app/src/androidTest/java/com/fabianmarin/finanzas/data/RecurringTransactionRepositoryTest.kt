package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.RecurringTransactionRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecurringTransactionRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var accounts: AccountRepository
    private lateinit var recurring: RecurringTransactionRepository
    private var incomeCategory = 0L
    private var expenseCategory = 0L

    @Before
    fun setUp() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        accounts = AccountRepository(database.accountDao())
        recurring = RecurringTransactionRepository(database)
        val categories = CategoryRepository(database.categoryDao())
        categories.ensureDefaults()
        accounts.ensureDefault()
        incomeCategory = categories.observeByType(TransactionType.INCOME).first().first().id
        expenseCategory = categories.observeByType(TransactionType.EXPENSE).first().first().id
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun registraLosMovimientosVencidosYProgramaElSiguiente() = runTest {
        val account = accounts.defaultAccountId()
        recurring.save(
            null,
            "Salario",
            2_000_000_00,
            TransactionType.INCOME,
            incomeCategory,
            account,
            Recurrence.MONTHLY,
            LocalDate.of(2026, 10, 30),
        )
        recurring.save(
            null,
            "Gimnasio",
            100_000_00,
            TransactionType.EXPENSE,
            expenseCategory,
            account,
            Recurrence.MONTHLY,
            LocalDate.of(2026, 12, 20),
        )

        // El salario del 30 de octubre y el del 30 de noviembre; el de diciembre y el gimnasio aún no llegan.
        assertEquals(2, recurring.applyDue(LocalDate.of(2026, 12, 17)))

        assertEquals(4_000_000_00L, accounts.observeTotalBalance().first())
        val salary = recurring.observeAll().first().single { it.name == "Salario" }
        assertEquals(LocalDate.of(2026, 12, 30), salary.nextDate)
    }

    @Test
    fun aplicarDosVecesElMismoDiaNoDuplica() = runTest {
        recurring.save(
            null,
            "Arriendo",
            900_000_00,
            TransactionType.EXPENSE,
            expenseCategory,
            accounts.defaultAccountId(),
            Recurrence.WEEKLY,
            LocalDate.of(2026, 12, 10),
        )
        val today = LocalDate.of(2026, 12, 17)

        assertEquals(2, recurring.applyDue(today))
        assertEquals(0, recurring.applyDue(today))
        assertEquals(-1_800_000_00L, accounts.observeTotalBalance().first())
    }

    @Test
    fun losPausadosNoSeRegistran() = runTest {
        recurring.save(
            null,
            "Netflix",
            40_000_00,
            TransactionType.EXPENSE,
            expenseCategory,
            accounts.defaultAccountId(),
            Recurrence.MONTHLY,
            LocalDate.of(2026, 12, 1),
        )
        val id = recurring.observeAll().first().single().id
        recurring.setActive(id, false)

        assertEquals(0, recurring.applyDue(LocalDate.of(2026, 12, 17)))
        assertEquals(0L, accounts.observeTotalBalance().first())
    }
}
