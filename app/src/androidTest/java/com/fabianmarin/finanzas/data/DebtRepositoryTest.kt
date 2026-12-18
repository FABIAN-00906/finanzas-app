package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.DebtRepository
import com.fabianmarin.finanzas.domain.debts.DebtCalculator
import com.fabianmarin.finanzas.domain.debts.DebtDirection
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DebtRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var debts: DebtRepository
    private val today = LocalDate.of(2026, 12, 18)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        debts = DebtRepository(database)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun losAbonosBajanLoQueFaltaHastaSaldar() = runTest {
        val id = debts.save(null, "Andrés", DebtDirection.OWED_TO_ME, 200_000_00, today, today.plusDays(15), "Préstamo")

        assertTrue(debts.addPayment(id, 50_000_00, today))
        // No se puede abonar más de lo que falta.
        assertFalse(debts.addPayment(id, 200_000_00, today))
        assertEquals(150_000_00L, debts.observeDebts().first().single().remainingCents)

        val undo = debts.settle(id, today)
        assertTrue(debts.observeDebts().first().single().isSettled)
        assertEquals(2, debts.observePayments(id).first().size)

        undo!!.undo()
        assertEquals(150_000_00L, debts.observeDebts().first().single().remainingCents)
    }

    @Test
    fun elResumenSeparaLoQueMeDebenDeLoQueDebo() = runTest {
        debts.save(null, "Andrés", DebtDirection.OWED_TO_ME, 100_000_00, today, null, "")
        debts.save(null, "La tienda", DebtDirection.I_OWE, 30_000_00, today, null, "Fiado")

        val summary = DebtCalculator.summary(debts.observeDebts().first())
        assertEquals(100_000_00L, summary.owedToMeCents)
        assertEquals(30_000_00L, summary.iOweCents)
    }

    @Test
    fun borrarUnaDeudaSePuedeDeshacerConSusAbonos() = runTest {
        val id = debts.save(null, "Andrés", DebtDirection.OWED_TO_ME, 100_000_00, today, null, "")
        debts.addPayment(id, 40_000_00, today)

        val undo = debts.delete(id)
        assertTrue(debts.observeDebts().first().isEmpty())

        undo!!.undo()
        assertEquals(60_000_00L, debts.observeDebts().first().single().remainingCents)
    }
}
