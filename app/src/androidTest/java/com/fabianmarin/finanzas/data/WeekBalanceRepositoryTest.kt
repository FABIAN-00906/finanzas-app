package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.RecurringTransactionRepository
import com.fabianmarin.finanzas.data.repository.ScheduledPaymentRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.data.repository.WeekBalanceRepository
import com.fabianmarin.finanzas.data.repository.WorkRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import com.fabianmarin.finanzas.domain.work.PayCycle
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.domain.work.WorkSettings
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Balance de la semana en curso contra una base de datos real en memoria. */
@RunWith(AndroidJUnit4::class)
class WeekBalanceRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var transactions: TransactionRepository
    private lateinit var payments: ScheduledPaymentRepository
    private lateinit var work: WorkRepository
    private lateinit var balance: WeekBalanceRepository
    private var accountId = 0L
    private var expenseId = 0L
    private var incomeId = 0L

    // Pagan los sábados: la semana del martes 22 va del sábado 19 al viernes 25.
    private val saturday = LocalDate.of(2026, 12, 19)
    private val tuesday = LocalDate.of(2026, 12, 22)
    private val clock = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() = runTest {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
        ).build()
        transactions = TransactionRepository(database.transactionDao())
        val accounts = AccountRepository(database.accountDao())
        accounts.ensureDefault()
        accountId = accounts.defaultAccountId()
        payments = ScheduledPaymentRepository(database, transactions, accounts)
        work = WorkRepository(database, accounts, clock)
        balance = WeekBalanceRepository(work, accounts, transactions, payments, RecurringTransactionRepository(database))
        val categories = CategoryRepository(database.categoryDao())
        categories.ensureDefaults()
        expenseId = categories.observeByType(TransactionType.EXPENSE).first().first().id
        incomeId = categories.observeByType(TransactionType.INCOME).first().first().id
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun cuentaLoDeLaSemanaDesdeElDiaDePagoYSumaLoQueSobro() = runTest {
        work.saveProfile(WorkProfile(WorkSettings(80_000_00)))
        // Semana anterior: entraron 400.000 y se gastaron 350.000, sobraron 50.000.
        transactions.save(null, 400_000_00, TransactionType.INCOME, incomeId, "Pago", saturday.minusWeeks(1), accountId)
        transactions.save(null, 350_000_00, TransactionType.EXPENSE, expenseId, "Gastos", saturday.minusDays(1), accountId)
        // Esta semana: pago del sábado, mercado y un arriendo agendado para el viernes.
        transactions.save(null, 400_000_00, TransactionType.INCOME, incomeId, "Pago", saturday, accountId)
        transactions.save(null, 80_000_00, TransactionType.EXPENSE, expenseId, "Mercado", tuesday, accountId)
        payments.save(null, "Arriendo", 190_000_00, expenseId, saturday.plusDays(6), Recurrence.MONTHLY)

        val week = balance.observe(tuesday).first()

        assertEquals(PayCycle(saturday, saturday.plusDays(6)), week.cycle)
        assertEquals(50_000_00L, week.carriedOverCents)
        assertEquals(400_000_00L, week.incomeCents)
        assertEquals(80_000_00L, week.spentCents)
        assertEquals(190_000_00L, week.reservedCents)
        assertEquals(180_000_00L, week.leftoverCents)
    }

    @Test
    fun sinDiaDePagoLaSemanaEsDeLunesADomingo() = runTest {
        val week = balance.observe(tuesday).first()
        assertEquals(PayCycle(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 27)), week.cycle)
    }

    @Test
    fun unGastoDeLaSemanaQueVieneSeReparteSegunLoQueSeVaAGanar() = runTest {
        work.saveProfile(WorkProfile(WorkSettings(80_000_00)))
        // Ya pagaron la semana del 14: $400.000. La del 21 tiene el festivo de Navidad: se calcula $320.000.
        work.registerPayment(LocalDate.of(2026, 12, 14), 400_000_00, saturday)
        // Gasto del lunes 28, que cae en el ciclo del próximo pago.
        payments.save(null, "Gas", 72_000_00, expenseId, LocalDate.of(2026, 12, 28), Recurrence.NONE)

        val reserved = balance.observe(tuesday).first().reserved.single()

        // 72.000 × 400 / 720 = 40.000 de este pago; 32.000 del siguiente.
        assertEquals(40_000_00L, reserved.thisWeekCents)
        assertEquals(32_000_00L, reserved.laterCents)
    }
}
