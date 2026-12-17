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
class CategoryRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var categories: CategoryRepository
    private lateinit var transactions: TransactionRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        categories = CategoryRepository(database.categoryDao())
        transactions = TransactionRepository(database.transactionDao())
        runBlocking { AccountRepository(database.accountDao()).ensureDefault() }
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun unaCategoriaNuevaApareceParaRegistrar() = runTest {
        categories.save(null, "Gimnasio", "fitness", 0xFF10B981, TransactionType.EXPENSE)

        val visible = categories.observeByType(TransactionType.EXPENSE).first()
        assertEquals(listOf("Gimnasio"), visible.map { it.name })
    }

    @Test
    fun unaCategoriaOcultaNoSeOfreceSalvoAlEditarUnMovimientoQueLaUsa() = runTest {
        categories.save(null, "Cine", "movie", 0xFFEC4899, TransactionType.EXPENSE)
        val cine = categories.observeByType(TransactionType.EXPENSE).first().single()

        categories.setHidden(cine.id, true)

        assertTrue(categories.observeByType(TransactionType.EXPENSE).first().isEmpty())
        assertTrue(categories.observeByUsage(TransactionType.EXPENSE).first().isEmpty())
        assertEquals(listOf(cine.id), categories.observeByType(TransactionType.EXPENSE, alwaysInclude = cine.id).first().map { it.id })
        assertTrue(categories.observeForManagement(TransactionType.EXPENSE).first().single().category.hidden)
    }

    @Test
    fun noSeBorraUnaCategoriaConMovimientos() = runTest {
        categories.save(null, "Mercado", "cart", 0xFF84CC16, TransactionType.EXPENSE)
        val mercado = categories.observeByType(TransactionType.EXPENSE).first().single()
        transactions.save(null, 50_000_00, TransactionType.EXPENSE, mercado.id, "", LocalDate.of(2026, 12, 1), accountId = 1)

        assertFalse(categories.delete(mercado.id))
        assertEquals(1, categories.observeForManagement(TransactionType.EXPENSE).first().single().usageCount)
    }

    @Test
    fun editarNoCambiaElTipoDeLaCategoria() = runTest {
        categories.save(null, "Salario", "payments", 0xFF10B981, TransactionType.INCOME)
        val salario = categories.observeByType(TransactionType.INCOME).first().single()

        categories.save(salario.id, "Sueldo", "bank", 0xFF6366F1, TransactionType.EXPENSE)

        val updated = categories.observeByType(TransactionType.INCOME).first().single()
        assertEquals("Sueldo", updated.name)
        assertEquals("bank", updated.iconKey)
    }
}
