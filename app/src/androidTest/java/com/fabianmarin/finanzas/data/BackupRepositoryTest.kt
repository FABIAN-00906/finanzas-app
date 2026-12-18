package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.backup.BackupRepository
import com.fabianmarin.finanzas.data.backup.RestoreResult
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.DebtRepository
import com.fabianmarin.finanzas.data.repository.SavingsGoalRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.data.repository.WorkRepository
import com.fabianmarin.finanzas.domain.debts.DebtDirection
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.work.DayMark
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.domain.work.WorkSettings
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var backup: BackupRepository
    private lateinit var transactions: TransactionRepository
    private lateinit var accounts: AccountRepository
    private lateinit var goals: SavingsGoalRepository
    private lateinit var work: WorkRepository
    private lateinit var debts: DebtRepository
    private val today = LocalDate.of(2026, 12, 17)

    @Before
    fun setUp() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        backup = BackupRepository(database) { 0L }
        transactions = TransactionRepository(database.transactionDao())
        accounts = AccountRepository(database.accountDao())
        goals = SavingsGoalRepository(database.savingsGoalDao())
        work = WorkRepository(database, accounts, Clock.systemDefaultZone())
        debts = DebtRepository(database)
        CategoryRepository(database.categoryDao()).ensureDefaults()
        accounts.ensureDefault()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun restaurarUnaCopiaDejaLosDatosIguales() = runTest {
        val category = database.backupDao().categories().first { it.type == TransactionType.EXPENSE }.id
        val account = accounts.defaultAccountId()
        transactions.save(null, 80_000_00, TransactionType.EXPENSE, category, "Mercado; frutas", today, account)
        goals.save(null, "Viaje", "travel", 0xFF0EA5E9, 1_000_000_00, today.plusMonths(3))
        goals.deposit(goals.observeGoals().first().single().id, 100_000_00, today)
        work.saveProfile(WorkProfile(WorkSettings(80_000_00), accountId = account, autoPlan = true))
        work.setMark(today.plusDays(2), DayMark(true, 40_000_00, "Medio día"))
        work.registerPayment(today.minusDays(3), 400_000_00, today)
        val debtId = debts.save(null, "Andrés", DebtDirection.OWED_TO_ME, 100_000_00, today, null, "")
        debts.addPayment(debtId, 30_000_00, today)
        val json = backup.exportJson()

        // Cambios después de la copia que la restauración debe borrar.
        transactions.save(null, 5_000_00, TransactionType.EXPENSE, category, "Tinto", today, account)
        goals.delete(goals.observeGoals().first().single().id)
        work.removePayment(today.minusDays(3))
        work.setMark(today.plusDays(2), null)
        debts.delete(debtId)

        assertEquals(RestoreResult.Restored(transactions = 2), backup.restoreJson(json))
        assertEquals(json, backup.exportJson())
        assertEquals(100_000_00L, goals.observeTotalSaved().first())
        assertEquals(listOf(400_000_00L), work.observePayments(today.minusDays(7), today).first().map { it.amountCents })
        assertEquals(70_000_00L, debts.observeDebts().first().single().remainingCents)
    }

    @Test
    fun unArchivoQueNoEsCopiaNoBorraNada() = runTest {
        val before = backup.exportJson()

        assertEquals(RestoreResult.InvalidFile, backup.restoreJson("hola"))
        assertEquals(RestoreResult.InvalidFile, backup.restoreJson("""{"app":"otra","schemaVersion":1,"exportedAt":0}"""))
        assertEquals(before, backup.exportJson())
    }

    @Test
    fun unaCopiaConDatosInconsistentesNoCambiaNada() = runTest {
        val before = backup.exportJson()
        // Un movimiento que apunta a una categoría que no existe en la copia.
        val broken = """
            {"app":"rendi","schemaVersion":${FinanzasDatabase.VERSION},"exportedAt":0,
             "transactions":[{"id":1,"amountCents":100,"type":"EXPENSE","categoryId":99,"accountId":99,
             "note":"","epochDay":0,"createdAt":0}]}
        """.trimIndent()

        assertEquals(RestoreResult.InvalidFile, backup.restoreJson(broken))
        assertEquals(before, backup.exportJson())
    }

    @Test
    fun unaCopiaDeUnaVersionMasNuevaSeRechaza() = runTest {
        val json = """{"app":"rendi","schemaVersion":${FinanzasDatabase.VERSION + 1},"exportedAt":0}"""
        assertEquals(RestoreResult.NewerVersion, backup.restoreJson(json))
        assertTrue(database.backupDao().categories().isNotEmpty())
    }

    @Test
    fun elCsvIncluyeLosMovimientosConNombres() = runTest {
        val category = database.backupDao().categories().first { it.type == TransactionType.EXPENSE }
        transactions.save(null, 12_500_00, TransactionType.EXPENSE, category.id, "", today, accounts.defaultAccountId())

        val lines = backup.exportCsv().lines()
        assertEquals("2026-12-17;Gasto;${category.name};Principal;-12500,00;", lines[1])
    }
}
