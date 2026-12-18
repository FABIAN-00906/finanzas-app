package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.WorkRepository
import com.fabianmarin.finanzas.domain.widget.TodayAction
import com.fabianmarin.finanzas.domain.work.DayMark
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.domain.work.WorkSettings
import com.fabianmarin.finanzas.widget.WorkWidgetLoader
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkWidgetLoaderTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var work: WorkRepository
    private lateinit var loader: WorkWidgetLoader

    // Sábado 19 de diciembre de 2026: la cuenta arranca el lunes 14.
    private val saturday = LocalDate.of(2026, 12, 19)
    private val clock = Clock.fixed(Instant.parse("2026-12-19T15:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        work = WorkRepository(database, AccountRepository(database.accountDao()), clock)
        loader = WorkWidgetLoader(work)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun sinConfigurarElWidgetInvitaAConfigurar() = runTest {
        assertFalse(loader.load(saturday).isConfigured)
    }

    @Test
    fun elSabadoPreguntaYAlMarcarSumaElDia() = runTest {
        work.saveProfile(WorkProfile(WorkSettings(80_000_00)))

        val asking = loader.load(saturday)
        assertEquals(TodayAction.ASK, asking.todayAction)
        assertEquals(5 * 80_000_00L, asking.amountCents)

        work.setMark(saturday, DayMark(true))

        val answered = loader.load(saturday)
        assertEquals(TodayAction.NONE, answered.todayAction)
        assertEquals(6 * 80_000_00L, answered.amountCents)
    }
}
