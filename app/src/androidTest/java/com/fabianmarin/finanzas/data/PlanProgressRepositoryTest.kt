package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import com.fabianmarin.finanzas.data.repository.AccountRepository
import com.fabianmarin.finanzas.data.repository.CategoryRepository
import com.fabianmarin.finanzas.data.repository.PlanProgressRepository
import com.fabianmarin.finanzas.data.repository.RecurringTransactionRepository
import com.fabianmarin.finanzas.data.repository.ScheduledPaymentRepository
import com.fabianmarin.finanzas.data.repository.SpendingPlanRepository
import com.fabianmarin.finanzas.data.repository.TransactionRepository
import com.fabianmarin.finanzas.domain.model.TransactionType
import com.fabianmarin.finanzas.domain.payments.Recurrence
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** El plan aparta la plata de los pagos que caen dentro de él, contra una base de datos real en memoria. */
@RunWith(AndroidJUnit4::class)
class PlanProgressRepositoryTest {

    private lateinit var database: FinanzasDatabase
    private lateinit var transactions: TransactionRepository
    private lateinit var payments: ScheduledPaymentRepository
    private lateinit var recurring: RecurringTransactionRepository
    private lateinit var plans: SpendingPlanRepository
    private lateinit var progress: PlanProgressRepository
    private var accountId = 0L
    private var categoryId = 0L

    // Pago del sábado 19 que tiene que alcanzar hasta el viernes 25.
    private val payday = LocalDate.of(2026, 12, 19)
    private val monday = LocalDate.of(2026, 12, 21)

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
        recurring = RecurringTransactionRepository(database)
        plans = SpendingPlanRepository(database.spendingPlanDao())
        progress = PlanProgressRepository(plans, transactions, payments, recurring)
        val categories = CategoryRepository(database.categoryDao())
        categories.ensureDefaults()
        categoryId = categories.observeByType(TransactionType.EXPENSE).first().first().id
        plans.save(null, "Plata de la semana", 400_000_00, payday, payday.plusDays(6))
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun sinPlanNoHayProgreso() = runTest {
        assertNull(progress.get(payday.plusDays(30)))
    }

    @Test
    fun elPagoDelLunesQuedaApartadoDesdeElSabadoYAlPagarloNoSeCuentaDosVeces() = runTest {
        payments.save(null, "Arriendo", 190_000_00, categoryId, monday, Recurrence.MONTHLY)

        val saturday = progress.get(payday)!!
        assertEquals(190_000_00L, saturday.reservedCents)
        assertEquals(210_000_00L, saturday.budgetCents)
        assertEquals(30_000_00L, saturday.dailyAllowanceCents)

        // El lunes se paga el arriendo: deja de estar apartado y no se come la plata del día a día.
        payments.markPaid(payments.observePending().first().single(), registerExpense = true, today = monday)
        val afterPaying = progress.get(monday)!!
        assertEquals(0L, afterPaying.reservedCents)
        assertEquals(190_000_00L, afterPaying.committedCents)
        assertEquals(0L, afterPaying.spentCents)
        assertEquals(210_000_00L, afterPaying.remainingCents)
    }

    @Test
    fun losGastosDelDiaADiaSiguenContando() = runTest {
        transactions.save(null, 50_000_00, TransactionType.EXPENSE, categoryId, "Mercado", payday, accountId)

        val today = progress.get(payday)!!
        assertEquals(50_000_00L, today.spentCents)
        assertEquals(350_000_00L, today.remainingCents)
    }

    @Test
    fun losGastosFijosQueSeRegistranSolosTambienSonApartados() = runTest {
        recurring.save(null, "Internet", 90_000_00, TransactionType.EXPENSE, categoryId, accountId, Recurrence.MONTHLY, monday)
        assertEquals(90_000_00L, progress.get(payday)!!.reservedCents)

        recurring.applyDue(monday)
        val afterApplying = progress.get(monday)!!
        assertEquals(0L, afterApplying.reservedCents)
        assertEquals(90_000_00L, afterApplying.committedCents)
        assertEquals(0L, afterApplying.spentCents)
    }
}
