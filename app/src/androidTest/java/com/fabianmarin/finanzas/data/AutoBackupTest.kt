package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.backup.AutoBackup
import com.fabianmarin.finanzas.data.backup.BackupRepository
import com.fabianmarin.finanzas.data.backup.RestoreResult
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AutoBackupTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var directory: File
    private lateinit var transactions: TransactionRepository
    private lateinit var accounts: AccountRepository
    private lateinit var autoBackup: AutoBackup

    @Before
    fun setUp() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, FinanzasDatabase::class.java).build()
        directory = File(context.cacheDir, "respaldos-prueba").apply { deleteRecursively() }
        transactions = TransactionRepository(database.transactionDao())
        accounts = AccountRepository(database.accountDao())
        CategoryRepository(database.categoryDao()).ensureDefaults()
        accounts.ensureDefault()
        autoBackup = AutoBackup(directory, BackupRepository(database))
    }

    @After
    fun tearDown() {
        database.close()
        directory.deleteRecursively()
    }

    @Test
    fun sinCopiaNoHayNadaQueRestaurar() = runTest {
        assertNull(autoBackup.lastSavedMillis.value)
        assertNull(autoBackup.restore())
    }

    @Test
    fun laCopiaAutomaticaSeGuardaYDevuelveLosDatos() = runTest {
        val category = database.backupDao().categories().first { it.type == TransactionType.EXPENSE }.id
        transactions.save(
            null,
            25_000_00,
            TransactionType.EXPENSE,
            category,
            "Almuerzo",
            LocalDate.of(2026, 12, 18),
            accounts.defaultAccountId(),
        )

        autoBackup.save()

        assertNotNull(autoBackup.lastSavedMillis.value)
        assertTrue(File(directory, AutoBackup.FILE_NAME).exists())
        assertTrue(directory.listFiles().orEmpty().none { it.name.endsWith(".tmp") })

        // Se borra el movimiento y la copia lo devuelve.
        val id = transactions.observeRecent(10).first().single().id
        transactions.delete(id)
        val result = autoBackup.restore()

        assertTrue(result is RestoreResult.Restored)
        assertEquals(1, (result as RestoreResult.Restored).transactions)
    }
}
