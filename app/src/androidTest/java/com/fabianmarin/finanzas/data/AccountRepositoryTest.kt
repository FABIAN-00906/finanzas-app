package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccountRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var accounts: AccountRepository
    private lateinit var transactions: TransactionRepository
    private var expenseCategory = 0L
    private var incomeCategory = 0L
    private val today = LocalDate.of(2026, 12, 17)

    @Before
    fun setUp() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        accounts = AccountRepository(database.accountDao())
        transactions = TransactionRepository(database.transactionDao())
        val categories = CategoryRepository(database.categoryDao())
        categories.ensureDefaults()
        accounts.ensureDefault()
        expenseCategory = categories.observeByType(TransactionType.EXPENSE).first().first().id
        incomeCategory = categories.observeByType(TransactionType.INCOME).first().first().id
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun elSaldoDeCadaCuentaSumaMovimientosYTransferencias() = runTest {
        accounts.save(null, "Nequi", "phone", 0xFFEC4899, initialBalanceCents = 100_000_00)
        val (principal, nequi) = accounts.observeAccounts().first()
        transactions.save(null, 1_000_000_00, TransactionType.INCOME, incomeCategory, "", today, principal.id)
        transactions.save(null, 50_000_00, TransactionType.EXPENSE, expenseCategory, "", today, nequi.id)

        accounts.transfer(principal.id, nequi.id, 200_000_00, today, "Recarga")

        val balances = accounts.observeAccounts().first().associate { it.name to it.balanceCents }
        assertEquals(800_000_00L, balances["Principal"])
        assertEquals(250_000_00L, balances["Nequi"])
        // Las transferencias no cambian el total.
        assertEquals(1_050_000_00L, accounts.observeTotalBalance().first())
        assertEquals("Principal", accounts.observeRecentTransfers().first().single().fromName)
    }

    @Test
    fun unaCuentaConMovimientosNoSeBorraPeroSeArchiva() = runTest {
        val principal = accounts.observeAccounts().first().single()
        transactions.save(null, 10_000_00, TransactionType.EXPENSE, expenseCategory, "", today, principal.id)

        assertFalse(accounts.delete(principal.id))
        accounts.setArchived(principal.id, true)

        assertTrue(accounts.observeAccounts().first().single().archived)
    }

    @Test
    fun siTodasEstanArchivadasSeCreaUnaCuentaPorDefecto() = runTest {
        val principal = accounts.observeAccounts().first().single()
        accounts.setArchived(principal.id, true)

        val defaultId = accounts.defaultAccountId()

        assertEquals(2, accounts.observeAccounts().first().size)
        assertTrue(defaultId != principal.id)
    }
}
