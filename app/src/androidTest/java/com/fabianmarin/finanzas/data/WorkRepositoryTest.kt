package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.data.repository.WorkRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.domain.work.WorkSettings
import java.time.DayOfWeek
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
class WorkRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var work: WorkRepository
    private lateinit var transactions: TransactionRepository
    private val weekStart = LocalDate.of(2026, 12, 14)
    private val payday = LocalDate.of(2026, 12, 19)

    @Before
    fun setUp() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        val accounts = AccountRepository(database.accountDao())
        CategoryRepository(database.categoryDao()).ensureDefaults()
        accounts.ensureDefault()
        work = WorkRepository(database, accounts)
        transactions = TransactionRepository(database.transactionDao())
    }

    @After
    fun tearDown() = database.close()

    private suspend fun paymentAmounts() = work.observePayments(weekStart.minusWeeks(4), weekStart.plusWeeks(4)).first().map {
        it.amountCents
    }

    @Test
    fun laConfiguracionSeGuardaConSusDias() = runTest {
        assertNull(work.observeProfile().first())
        val sixDays = DayOfWeek.entries.take(6).toSet()

        work.saveProfile(WorkProfile(WorkSettings(80_000_00, sixDays)))

        val saved = work.observeProfile().first()
        assertEquals(80_000_00L, saved?.settings?.dailyRateCents)
        assertEquals(sixDays, saved?.settings?.usualDays)
        assertNull(saved?.categoryId)
    }

    @Test
    fun losDiasMarcadosSeGuardanYSeBorran() = runTest {
        val saturday = weekStart.plusDays(5)
        work.setMark(saturday, true)
        work.setMark(weekStart, false)
        assertEquals(mapOf(saturday to true, weekStart to false), work.observeMarks(weekStart, weekStart.plusDays(6)).first())

        work.setMark(saturday, null)
        assertEquals(mapOf(weekStart to false), work.observeMarks(weekStart, weekStart.plusDays(6)).first())
    }

    @Test
    fun elPagoDeLaSemanaQuedaComoIngresoYSePuedeDeshacer() = runTest {
        work.saveProfile(WorkProfile(WorkSettings(80_000_00)))
        val undo = work.registerPayment(weekStart, 400_000_00, payday)

        assertNotNull(undo)
        assertEquals(listOf(400_000_00L), paymentAmounts())
        assertEquals(400_000_00L, transactions.observeSum(TransactionType.INCOME, payday, payday).first())
        val income = transactions.observeRecent(1).first().single()
        assertEquals("Salario", income.category.name)
        assertEquals("Pago semana 14 – 20 dic", income.note)

        // La misma semana no se paga dos veces.
        assertNull(work.registerPayment(weekStart, 1_00, payday))

        undo!!.undo()
        assertTrue(paymentAmounts().isEmpty())
        assertEquals(0L, transactions.observeSum(TransactionType.INCOME, payday, payday).first())
    }

    @Test
    fun borrarElIngresoQuitaElPagoYDeshacerLoDevuelve() = runTest {
        work.registerPayment(weekStart, 320_000_00, payday)
        val incomeId = transactions.observeRecent(1).first().single().id

        val undo = transactions.delete(incomeId)
        assertTrue(paymentAmounts().isEmpty())

        undo!!.undo()
        assertEquals(listOf(320_000_00L), paymentAmounts())
    }

    @Test
    fun quitarElPagoSePuedeDeshacer() = runTest {
        work.registerPayment(weekStart, 320_000_00, payday)

        val undo = work.removePayment(weekStart)
        assertTrue(paymentAmounts().isEmpty())
        assertNull(work.removePayment(weekStart))

        undo!!.undo()
        assertEquals(listOf(320_000_00L), paymentAmounts())
    }
}
