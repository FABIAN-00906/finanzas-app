package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.SavingsGoalRepository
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
class SavingsGoalRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var goals: SavingsGoalRepository
    private val today = LocalDate.of(2026, 12, 17)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        goals = SavingsGoalRepository(database.savingsGoalDao())
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun losAbonosYRetirosSumanEnLaMeta() = runTest {
        goals.save(null, "Viaje", "travel", 0xFF0EA5E9, 2_000_000_00, LocalDate.of(2027, 6, 1))
        val id = goals.observeGoals().first().single().id

        goals.deposit(id, 500_000_00, today)
        goals.deposit(id, 300_000_00, today, "Prima")
        assertTrue(goals.withdraw(id, 100_000_00, today))

        val goal = goals.observeGoals().first().single()
        assertEquals(700_000_00L, goal.savedCents)
        assertEquals(LocalDate.of(2027, 6, 1), goal.deadline)
        assertEquals(3, goals.observeContributions(id).first().size)
        assertEquals(700_000_00L, goals.observeTotalSaved().first())
    }

    @Test
    fun noSePuedeSacarMasDeLoAhorrado() = runTest {
        goals.save(null, "Celular", "phone", 0xFF6366F1, 1_000_000_00, null)
        val id = goals.observeGoals().first().single().id
        goals.deposit(id, 200_000_00, today)

        assertFalse(goals.withdraw(id, 200_000_01, today))
        assertEquals(200_000_00L, goals.observeGoals().first().single().savedCents)
    }

    @Test
    fun noSeBorraUnAbonoSiYaSeRetiroEsaPlata() = runTest {
        goals.save(null, "Moto", "car", 0xFF6366F1, 5_000_000_00, null)
        val id = goals.observeGoals().first().single().id
        val deposit = goals.deposit(id, 300_000_00, today)
        assertTrue(goals.withdraw(id, 200_000_00, today))

        assertFalse(goals.deleteContribution(deposit))
        val withdrawal = goals.observeContributions(id).first().first { it.amountCents < 0 }.id
        assertTrue(goals.deleteContribution(withdrawal))
        assertTrue(goals.deleteContribution(deposit))
        assertEquals(0L, goals.observeGoals().first().single().savedCents)
    }

    @Test
    fun editarConservaLosAbonosYBorrarLosElimina() = runTest {
        goals.save(null, "Colchón", "savings", 0xFF10B981, 3_000_000_00, null)
        val id = goals.observeGoals().first().single().id
        goals.deposit(id, 1_000_000_00, today)

        goals.save(id, "Fondo de emergencia", "savings", 0xFF10B981, 5_000_000_00, null)
        val edited = goals.observeGoals().first().single()
        assertEquals("Fondo de emergencia", edited.name)
        assertEquals(1_000_000_00L, edited.savedCents)

        goals.delete(id)
        assertTrue(goals.observeGoals().first().isEmpty())
        assertEquals(0L, goals.observeTotalSaved().first())
    }

    @Test
    fun lasMetasCumplidasVanAlFinal() = runTest {
        goals.save(null, "Lograda", "savings", 0xFF10B981, 100_000_00, null)
        goals.save(null, "Pendiente", "travel", 0xFF0EA5E9, 900_000_00, LocalDate.of(2027, 3, 1))
        val lograda = goals.observeGoals().first().first { it.name == "Lograda" }.id
        goals.deposit(lograda, 100_000_00, today)

        assertEquals(listOf("Pendiente", "Lograda"), goals.observeGoals().first().map { it.name })
    }
}
