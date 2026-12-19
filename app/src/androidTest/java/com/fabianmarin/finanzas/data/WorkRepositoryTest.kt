package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.SavingsGoalRepository
import com.fabianmarin.finanzas.data.repository.SpendingPlanRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.data.repository.WorkRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.work.DayMark
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.domain.work.WorkSettings
import java.time.Clock
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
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
    private lateinit var plans: SpendingPlanRepository
    private val weekStart = LocalDate.of(2026, 12, 14)
    private val payday = LocalDate.of(2026, 12, 19)
    private val clock = Clock.fixed(Instant.parse("2026-12-17T15:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() = runBlocking {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        val accounts = AccountRepository(database.accountDao())
        CategoryRepository(database.categoryDao()).ensureDefaults()
        accounts.ensureDefault()
        work = WorkRepository(database, accounts, clock)
        transactions = TransactionRepository(database.transactionDao())
        plans = SpendingPlanRepository(database.spendingPlanDao())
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

        work.saveProfile(WorkProfile(WorkSettings(80_000_00, sixDays), payDay = DayOfWeek.MONDAY, autoPlan = false))

        val saved = work.observeProfile().first()
        assertEquals(80_000_00L, saved?.settings?.dailyRateCents)
        assertEquals(sixDays, saved?.settings?.usualDays)
        assertNull(saved?.categoryId)
        assertEquals(DayOfWeek.MONDAY, saved?.payDay)
        assertEquals(false, saved?.autoPlan)
        assertEquals(true, saved?.reminders)
        assertEquals(weekStart, saved?.settings?.startDate)
    }

    @Test
    fun alEditarLaTarifaNoSeMueveElInicioDeLaCuenta() = runTest {
        work.saveProfile(WorkProfile(WorkSettings(80_000_00)))
        val changed = WorkRepository(database, AccountRepository(database.accountDao()), Clock.offset(clock, Duration.ofDays(30)))

        changed.saveProfile(WorkProfile(WorkSettings(90_000_00)))

        val saved = work.observeProfile().first()
        assertEquals(90_000_00L, saved?.settings?.dailyRateCents)
        assertEquals(weekStart, saved?.settings?.startDate)
    }

    @Test
    fun losDiasMarcadosSeGuardanYSeBorran() = runTest {
        val saturday = weekStart.plusDays(5)
        work.setMark(saturday, DayMark(true, 120_000_00, "Horas extra"))
        work.setMark(weekStart, DayMark(false))
        assertEquals(
            mapOf(saturday to DayMark(true, 120_000_00, "Horas extra"), weekStart to DayMark(false)),
            work.observeMarks(weekStart, weekStart.plusDays(6)).first(),
        )

        work.setMark(saturday, null)
        assertEquals(mapOf(weekStart to DayMark(false)), work.observeMarks(weekStart, weekStart.plusDays(6)).first())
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

        // Con el plan automático, la plata del pago queda como plan de la semana.
        val plan = plans.observeActive(payday).first()
        assertEquals(400_000_00L, plan?.amountCents)
        assertEquals(payday.plusDays(6), plan?.endDate)

        undo!!.undo()
        assertTrue(paymentAmounts().isEmpty())
        assertEquals(0L, transactions.observeSum(TransactionType.INCOME, payday, payday).first())
        assertNull(plans.observeActive(payday).first())
    }

    @Test
    fun sinPlanAutomaticoSoloQuedaElIngreso() = runTest {
        work.saveProfile(WorkProfile(WorkSettings(80_000_00), autoPlan = false))
        work.registerPayment(weekStart, 400_000_00, payday)

        assertNull(plans.observeActive(payday).first())
        assertEquals(listOf(400_000_00L), paymentAmounts())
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
        work.saveProfile(WorkProfile(WorkSettings(80_000_00)))
        work.registerPayment(weekStart, 320_000_00, payday)

        val undo = work.removePayment(weekStart)
        assertTrue(paymentAmounts().isEmpty())
        assertNull(plans.observeActive(payday).first())
        assertNull(work.removePayment(weekStart))

        undo!!.undo()
        assertEquals(listOf(320_000_00L), paymentAmounts())
        assertEquals(320_000_00L, plans.observeActive(payday).first()?.amountCents)
    }

    @Test
    fun conAhorroAutomaticoUnaParteDelPagoVaALaMeta() = runTest {
        val goals = SavingsGoalRepository(database.savingsGoalDao())
        goals.save(null, "Moto", "bike", 0xFF6366F1, 5_000_000_00, null)
        val goal = goals.observeGoals().first().single()
        work.saveProfile(WorkProfile(WorkSettings(80_000_00), savingsGoalId = goal.id, savingsPercent = 10))

        val undo = work.registerPayment(weekStart, 400_000_00, payday)

        assertEquals(40_000_00L, goals.observeGoals().first().single().savedCents)
        assertEquals(360_000_00L, plans.observeActive(payday).first()?.amountCents)
        assertEquals(40_000_00L, work.observePayments(weekStart, weekStart).first().single().savedCents)

        undo!!.undo()
        assertEquals(0L, goals.observeGoals().first().single().savedCents)

        // Quitar el pago también quita lo apartado, y deshacer lo devuelve.
        work.registerPayment(weekStart, 400_000_00, payday)
        val undoRemove = work.removePayment(weekStart)
        assertEquals(0L, goals.observeGoals().first().single().savedCents)
        undoRemove!!.undo()
        assertEquals(40_000_00L, goals.observeGoals().first().single().savedCents)
    }

    @Test
    fun siLaMetaSeBorroElPagoNoApartaNada() = runTest {
        val goals = SavingsGoalRepository(database.savingsGoalDao())
        goals.save(null, "Viaje", "flight", 0xFF6366F1, 1_000_000_00, null)
        val goal = goals.observeGoals().first().single()
        work.saveProfile(WorkProfile(WorkSettings(80_000_00), savingsGoalId = goal.id, savingsPercent = 20))
        goals.delete(goal.id)

        work.registerPayment(weekStart, 400_000_00, payday)

        assertEquals(400_000_00L, plans.observeActive(payday).first()?.amountCents)
        assertEquals(0L, work.observePayments(weekStart, weekStart).first().single().savedCents)
    }

    @Test
    fun siElPagoLlegaTardeElPlanIgualTerminaElDiaAntesDelSiguientePago() = runTest {
        work.saveProfile(WorkProfile(WorkSettings(80_000_00)))
        val monday = payday.plusDays(2)

        work.registerPayment(weekStart, 400_000_00, monday)

        assertEquals(LocalDate.of(2026, 12, 25), plans.observeActive(monday).first()?.endDate)
    }
}
