package com.fabianmarin.finanzas.data

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fabianmarin.finanzas.data.local.FinanzasDatabase
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Verifica que actualizar la app no borre ni dañe los datos de versiones anteriores. */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), FinanzasDatabase::class.java)

    @Test
    fun migrarDesdeLaVersion1ConservaLosDatos() = runTest {
        helper.createDatabase(DB_NAME, 1).apply {
            execSQL("INSERT INTO categories (id, name, icon_key, color, type) VALUES (1, 'Mercado', 'cart', 0, 'EXPENSE')")
            execSQL("INSERT INTO categories (id, name, icon_key, color, type) VALUES (2, 'Salario', 'payments', 0, 'INCOME')")
            execSQL(
                "INSERT INTO transactions (amount_cents, type, category_id, note, epoch_day, created_at) " +
                    "VALUES (5000000, 'INCOME', 2, 'Quincena', 20000, 0)",
            )
            execSQL(
                "INSERT INTO transactions (amount_cents, type, category_id, note, epoch_day, created_at) " +
                    "VALUES (1200000, 'EXPENSE', 1, 'Mercado del mes', 20001, 0)",
            )
            execSQL("INSERT INTO budgets (category_id, year_month, limit_cents) VALUES (1, 202612, 3000000)")
            close()
        }

        // Valida que el esquema final sea idéntico al que espera Room.
        helper.runMigrationsAndValidate(DB_NAME, FinanzasDatabase.VERSION, true, *FinanzasDatabase.ALL_MIGRATIONS).close()

        val database = Room.databaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FinanzasDatabase::class.java,
            DB_NAME,
        ).addMigrations(*FinanzasDatabase.ALL_MIGRATIONS).build()
        try {
            assertEquals(3_800_000L, database.accountDao().observeTotalBalance().first())
            // Los movimientos existentes quedan en la cuenta "Principal".
            assertEquals(listOf(3_800_000L), database.accountDao().observeWithBalances().first().map { it.balanceCents })
            assertEquals(2, database.categoryDao().count())
            // Las categorías existentes quedan visibles tras agregar la columna "hidden".
            assertEquals(false, database.categoryDao().getById(1)?.hidden)
        } finally {
            database.close()
        }
    }

    @Test
    fun migrarDesdeLaVersion2ConservaLosPlanes() {
        helper.createDatabase(DB_NAME, 2).apply {
            execSQL(
                "INSERT INTO spending_plans (name, amount_cents, start_epoch_day, end_epoch_day, created_at) " +
                    "VALUES ('Diciembre', 100000000, 20000, 20029, 0)",
            )
            close()
        }
        helper.runMigrationsAndValidate(DB_NAME, FinanzasDatabase.VERSION, true, *FinanzasDatabase.ALL_MIGRATIONS).use { db ->
            db.query("SELECT COUNT(*) FROM spending_plans").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
        }
    }

    @Test
    fun migrarDesdeLaVersion7PermitePagosDeTrabajo() {
        helper.createDatabase(DB_NAME, 7).apply {
            execSQL("INSERT INTO categories (id, name, icon_key, color, type, hidden) VALUES (1, 'Salario', 'payments', 0, 'INCOME', 0)")
            execSQL(
                "INSERT INTO accounts (id, name, icon_key, color, initial_balance_cents, archived, created_at) " +
                    "VALUES (1, 'Principal', 'wallet', 0, 0, 0, 0)",
            )
            execSQL(
                "INSERT INTO transactions (id, amount_cents, type, category_id, account_id, note, epoch_day, created_at) " +
                    "VALUES (1, 40000000, 'INCOME', 1, 1, 'Pago', 20000, 0)",
            )
            close()
        }
        helper.runMigrationsAndValidate(DB_NAME, FinanzasDatabase.VERSION, true, *FinanzasDatabase.ALL_MIGRATIONS).use { db ->
            db.execSQL("INSERT INTO work_profile (id, daily_rate_cents, usual_days, category_id, account_id) VALUES (1, 8000000, 31, 1, 1)")
            db.execSQL("INSERT INTO work_payments (week_start_epoch_day, transaction_id) VALUES (19998, 1)")
            db.query("SELECT COUNT(*) FROM transactions").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM work_payments").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
        }
    }

    @Test
    fun migrarDesdeLaVersion8ConservaLosPagosYDiasDeTrabajo() {
        helper.createDatabase(DB_NAME, 8).apply {
            execSQL("INSERT INTO categories (id, name, icon_key, color, type, hidden) VALUES (1, 'Salario', 'payments', 0, 'INCOME', 0)")
            execSQL(
                "INSERT INTO accounts (id, name, icon_key, color, initial_balance_cents, archived, created_at) " +
                    "VALUES (1, 'Principal', 'wallet', 0, 0, 0, 0)",
            )
            execSQL(
                "INSERT INTO transactions (id, amount_cents, type, category_id, account_id, note, epoch_day, created_at) " +
                    "VALUES (1, 40000000, 'INCOME', 1, 1, 'Pago', 20000, 0)",
            )
            execSQL("INSERT INTO work_profile (id, daily_rate_cents, usual_days, category_id, account_id) VALUES (1, 8000000, 31, 1, 1)")
            execSQL("INSERT INTO work_days (epoch_day, worked) VALUES (20003, 1)")
            execSQL("INSERT INTO work_payments (week_start_epoch_day, transaction_id) VALUES (19998, 1)")
            close()
        }
        helper.runMigrationsAndValidate(DB_NAME, FinanzasDatabase.VERSION, true, *FinanzasDatabase.ALL_MIGRATIONS).use { db ->
            // El perfil existente queda con pago los sábados, plan automático, avisos y la cuenta desde el lunes.
            db.query("SELECT pay_day, auto_plan, reminders, start_epoch_day FROM work_profile").use { cursor ->
                cursor.moveToFirst()
                assertEquals(listOf(6, 1, 1), listOf(cursor.getInt(0), cursor.getInt(1), cursor.getInt(2)))
                assertEquals(DayOfWeek.MONDAY, LocalDate.ofEpochDay(cursor.getLong(3)).dayOfWeek)
            }
            db.query("SELECT worked, amount_cents FROM work_days").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
                assertEquals(true, cursor.isNull(1))
            }
            db.query("SELECT transaction_id, plan_id FROM work_payments").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
                assertEquals(true, cursor.isNull(1))
            }
        }
    }

    @Test
    fun migrarDesdeLaVersion9AgregaLasDeudas() {
        helper.createDatabase(DB_NAME, 9).close()
        helper.runMigrationsAndValidate(DB_NAME, FinanzasDatabase.VERSION, true, *FinanzasDatabase.ALL_MIGRATIONS).use { db ->
            db.execSQL(
                "INSERT INTO debts (id, person, direction, amount_cents, epoch_day, due_epoch_day, note, created_at) " +
                    "VALUES (1, 'Andrés', 'OWED_TO_ME', 10000000, 20000, NULL, '', 0)",
            )
            db.execSQL("INSERT INTO debt_payments (debt_id, amount_cents, epoch_day, note, created_at) VALUES (1, 5000000, 20001, '', 0)")
            db.query("SELECT COUNT(*) FROM debt_payments").use { cursor ->
                cursor.moveToFirst()
                assertEquals(1, cursor.getInt(0))
            }
        }
    }

    @Test
    fun migrarDesdeLaVersion10AgregaElAhorroAutomatico() {
        helper.createDatabase(DB_NAME, 10).apply {
            execSQL(
                "INSERT INTO work_profile (id, daily_rate_cents, usual_days, pay_day, auto_plan, reminders) VALUES (1, 8000000, 31, 6, 1, 1)",
            )
            close()
        }
        helper.runMigrationsAndValidate(DB_NAME, FinanzasDatabase.VERSION, true, *FinanzasDatabase.ALL_MIGRATIONS).use { db ->
            // El perfil existente queda sin ahorro automático.
            db.query("SELECT savings_goal_id, savings_percent FROM work_profile").use { cursor ->
                cursor.moveToFirst()
                assertEquals(true, cursor.isNull(0))
                assertEquals(0, cursor.getInt(1))
            }
        }
    }

    @Test
    fun migrarDesdeLaVersion11DejaLosGastosComoDelDiaADia() {
        helper.createDatabase(DB_NAME, 11).apply {
            execSQL("INSERT INTO categories (id, name, icon_key, color, type) VALUES (1, 'Vivienda', 'home', 0, 'EXPENSE')")
            execSQL(
                "INSERT INTO accounts (id, name, icon_key, color, initial_balance_cents, archived, created_at) " +
                    "VALUES (1, 'Principal', 'wallet', 0, 0, 0, 0)",
            )
            execSQL(
                "INSERT INTO transactions (amount_cents, type, category_id, account_id, note, epoch_day, created_at) " +
                    "VALUES (19000000, 'EXPENSE', 1, 1, 'Arriendo', 20000, 0)",
            )
            close()
        }
        helper.runMigrationsAndValidate(DB_NAME, FinanzasDatabase.VERSION, true, *FinanzasDatabase.ALL_MIGRATIONS).use { db ->
            db.query("SELECT planned FROM transactions").use { cursor ->
                cursor.moveToFirst()
                assertEquals(0, cursor.getInt(0))
            }
        }
    }

    private companion object {
        const val DB_NAME = "migration-test.db"
    }
}
