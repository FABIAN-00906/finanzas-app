package com.fabianmarin.finanzas.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fabianmarin.finanzas.data.local.dao.AccountDao
import com.fabianmarin.finanzas.data.local.dao.BackupDao
import com.fabianmarin.finanzas.data.local.dao.BudgetDao
import com.fabianmarin.finanzas.data.local.dao.CategoryDao
import com.fabianmarin.finanzas.data.local.dao.DebtDao
import com.fabianmarin.finanzas.data.local.dao.RecurringTransactionDao
import com.fabianmarin.finanzas.data.local.dao.SavingsGoalDao
import com.fabianmarin.finanzas.data.local.dao.ScheduledPaymentDao
import com.fabianmarin.finanzas.data.local.dao.SpendingPlanDao
import com.fabianmarin.finanzas.data.local.dao.TransactionDao
import com.fabianmarin.finanzas.data.local.dao.WorkDao
import com.fabianmarin.finanzas.data.local.entity.AccountEntity
import com.fabianmarin.finanzas.data.local.entity.BudgetEntity
import com.fabianmarin.finanzas.data.local.entity.CategoryEntity
import com.fabianmarin.finanzas.data.local.entity.DebtEntity
import com.fabianmarin.finanzas.data.local.entity.DebtPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.GoalContributionEntity
import com.fabianmarin.finanzas.data.local.entity.RecurringTransactionEntity
import com.fabianmarin.finanzas.data.local.entity.SavingsGoalEntity
import com.fabianmarin.finanzas.data.local.entity.ScheduledPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.SpendingPlanEntity
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity
import com.fabianmarin.finanzas.data.local.entity.TransferEntity
import com.fabianmarin.finanzas.data.local.entity.WorkDayEntity
import com.fabianmarin.finanzas.data.local.entity.WorkPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.WorkProfileEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        SpendingPlanEntity::class,
        ScheduledPaymentEntity::class,
        AccountEntity::class,
        TransferEntity::class,
        RecurringTransactionEntity::class,
        SavingsGoalEntity::class,
        GoalContributionEntity::class,
        WorkProfileEntity::class,
        WorkDayEntity::class,
        WorkPaymentEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
    ],
    version = FinanzasDatabase.VERSION,
    exportSchema = true,
)
abstract class FinanzasDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun spendingPlanDao(): SpendingPlanDao
    abstract fun scheduledPaymentDao(): ScheduledPaymentDao
    abstract fun accountDao(): AccountDao
    abstract fun recurringTransactionDao(): RecurringTransactionDao
    abstract fun savingsGoalDao(): SavingsGoalDao
    abstract fun workDao(): WorkDao
    abstract fun debtDao(): DebtDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val VERSION = 12
        private const val DATABASE_NAME = "finanzas.db"

        /** v1 -> v2: agrega la tabla de planes "que rinda la plata". */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `spending_plans` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`amount_cents` INTEGER NOT NULL, " +
                        "`start_epoch_day` INTEGER NOT NULL, " +
                        "`end_epoch_day` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL)",
                )
            }
        }

        /** v2 -> v3: agrega la agenda de pagos. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `scheduled_payments` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`amount_cents` INTEGER NOT NULL, " +
                        "`category_id` INTEGER NOT NULL, " +
                        "`due_epoch_day` INTEGER NOT NULL, " +
                        "`recurrence` TEXT NOT NULL, " +
                        "`anchor_day` INTEGER NOT NULL, " +
                        "`paid` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_scheduled_payments_category_id` ON `scheduled_payments` (`category_id`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_scheduled_payments_due_epoch_day` ON `scheduled_payments` (`due_epoch_day`)",
                )
            }
        }

        /** v3 -> v4: permite ocultar categorías. */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `hidden` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * v4 -> v5: cuentas y transferencias. Todos los movimientos existentes pasan a la cuenta
         * "Principal". SQLite no permite agregar una llave foránea a una tabla existente, así que
         * la tabla de movimientos se recrea copiando los datos.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `accounts` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`icon_key` TEXT NOT NULL, " +
                        "`color` INTEGER NOT NULL, " +
                        "`initial_balance_cents` INTEGER NOT NULL, " +
                        "`archived` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "INSERT INTO `accounts` (`id`, `name`, `icon_key`, `color`, `initial_balance_cents`, `archived`, `created_at`) " +
                        "VALUES (1, 'Principal', 'wallet', ${0xFF6366F1}, 0, 0, ${System.currentTimeMillis()})",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `transfers` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`from_account_id` INTEGER NOT NULL, " +
                        "`to_account_id` INTEGER NOT NULL, " +
                        "`amount_cents` INTEGER NOT NULL, " +
                        "`epoch_day` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`from_account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                        "FOREIGN KEY(`to_account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfers_from_account_id` ON `transfers` (`from_account_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfers_to_account_id` ON `transfers` (`to_account_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transfers_epoch_day` ON `transfers` (`epoch_day`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `transactions_new` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`amount_cents` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`category_id` INTEGER NOT NULL, " +
                        "`account_id` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`epoch_day` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT , " +
                        "FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT )",
                )
                db.execSQL(
                    "INSERT INTO `transactions_new` " +
                        "(`id`, `amount_cents`, `type`, `category_id`, `account_id`, `note`, `epoch_day`, `created_at`) " +
                        "SELECT `id`, `amount_cents`, `type`, `category_id`, 1, `note`, `epoch_day`, `created_at` FROM `transactions`",
                )
                db.execSQL("DROP TABLE `transactions`")
                db.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_category_id` ON `transactions` (`category_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_epoch_day` ON `transactions` (`epoch_day`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_account_id` ON `transactions` (`account_id`)")
            }
        }

        /** v5 -> v6: movimientos fijos que se registran solos. */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recurring_transactions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`amount_cents` INTEGER NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`category_id` INTEGER NOT NULL, " +
                        "`account_id` INTEGER NOT NULL, " +
                        "`recurrence` TEXT NOT NULL, " +
                        "`anchor_day` INTEGER NOT NULL, " +
                        "`next_epoch_day` INTEGER NOT NULL, " +
                        "`active` INTEGER NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                        "FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recurring_transactions_category_id` ON `recurring_transactions` (`category_id`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recurring_transactions_account_id` ON `recurring_transactions` (`account_id`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recurring_transactions_next_epoch_day` ON `recurring_transactions` (`next_epoch_day`)",
                )
            }
        }

        /** v6 -> v7: metas de ahorro y sus abonos. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `savings_goals` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`icon_key` TEXT NOT NULL, " +
                        "`color` INTEGER NOT NULL, " +
                        "`target_cents` INTEGER NOT NULL, " +
                        "`deadline_epoch_day` INTEGER, " +
                        "`created_at` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `goal_contributions` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`goal_id` INTEGER NOT NULL, " +
                        "`amount_cents` INTEGER NOT NULL, " +
                        "`epoch_day` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`goal_id`) REFERENCES `savings_goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goal_contributions_goal_id` ON `goal_contributions` (`goal_id`)")
            }
        }

        /** v7 -> v8: "Mi trabajo" (tarifa por día, días marcados y pagos de cada semana). */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `work_profile` (" +
                        "`id` INTEGER NOT NULL, " +
                        "`daily_rate_cents` INTEGER NOT NULL, " +
                        "`usual_days` INTEGER NOT NULL, " +
                        "`category_id` INTEGER, " +
                        "`account_id` INTEGER, " +
                        "PRIMARY KEY(`id`), " +
                        "FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL , " +
                        "FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_profile_category_id` ON `work_profile` (`category_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_profile_account_id` ON `work_profile` (`account_id`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `work_days` (" +
                        "`epoch_day` INTEGER NOT NULL, " +
                        "`worked` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`epoch_day`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `work_payments` (" +
                        "`week_start_epoch_day` INTEGER NOT NULL, " +
                        "`transaction_id` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`week_start_epoch_day`), " +
                        "FOREIGN KEY(`transaction_id`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_work_payments_transaction_id` ON `work_payments` (`transaction_id`)",
                )
            }
        }

        /**
         * v8 -> v9: valor propio de cada día (medio día, horas extra), día de pago, plan automático y avisos.
         * `work_payments` gana una llave foránea al plan creado con el pago, así que se recrea copiando los datos.
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `work_profile` ADD COLUMN `pay_day` INTEGER DEFAULT 6")
                db.execSQL("ALTER TABLE `work_profile` ADD COLUMN `auto_plan` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `work_profile` ADD COLUMN `reminders` INTEGER NOT NULL DEFAULT 1")
                // Quien ya usaba "Mi trabajo" lleva la cuenta desde el lunes de esta semana.
                db.execSQL("ALTER TABLE `work_profile` ADD COLUMN `start_epoch_day` INTEGER")
                val monday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toEpochDay()
                db.execSQL("UPDATE `work_profile` SET `start_epoch_day` = $monday")
                db.execSQL("ALTER TABLE `work_days` ADD COLUMN `amount_cents` INTEGER")
                db.execSQL("ALTER TABLE `work_days` ADD COLUMN `note` TEXT")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `work_payments_new` (" +
                        "`week_start_epoch_day` INTEGER NOT NULL, " +
                        "`transaction_id` INTEGER NOT NULL, " +
                        "`plan_id` INTEGER, " +
                        "PRIMARY KEY(`week_start_epoch_day`), " +
                        "FOREIGN KEY(`transaction_id`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , " +
                        "FOREIGN KEY(`plan_id`) REFERENCES `spending_plans`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )",
                )
                db.execSQL(
                    "INSERT INTO `work_payments_new` (`week_start_epoch_day`, `transaction_id`) " +
                        "SELECT `week_start_epoch_day`, `transaction_id` FROM `work_payments`",
                )
                db.execSQL("DROP TABLE `work_payments`")
                db.execSQL("ALTER TABLE `work_payments_new` RENAME TO `work_payments`")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_work_payments_transaction_id` ON `work_payments` (`transaction_id`)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_work_payments_plan_id` ON `work_payments` (`plan_id`)")
            }
        }

        /** v9 -> v10: plata que me deben y que debo, con sus abonos. */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `debts` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`person` TEXT NOT NULL, " +
                        "`direction` TEXT NOT NULL, " +
                        "`amount_cents` INTEGER NOT NULL, " +
                        "`epoch_day` INTEGER NOT NULL, " +
                        "`due_epoch_day` INTEGER, " +
                        "`note` TEXT NOT NULL, " +
                        "`created_at` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `debt_payments` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`debt_id` INTEGER NOT NULL, " +
                        "`amount_cents` INTEGER NOT NULL, " +
                        "`epoch_day` INTEGER NOT NULL, " +
                        "`note` TEXT NOT NULL, " +
                        "`created_at` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_debt_payments_debt_id` ON `debt_payments` (`debt_id`)")
            }
        }

        /** v10 -> v11: una parte de cada pago de "Mi trabajo" puede ir a una meta de ahorro. */
        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `work_profile` ADD COLUMN `savings_goal_id` INTEGER")
                db.execSQL("ALTER TABLE `work_profile` ADD COLUMN `savings_percent` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `work_payments` ADD COLUMN `contribution_id` INTEGER")
            }
        }

        /** v11 -> v12: se marca qué gastos salieron de un pago agendado o de un gasto fijo. */
        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `planned` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Todas las migraciones en orden, para la app y para las pruebas. */
        val ALL_MIGRATIONS: Array<Migration> get() = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12,
        )

        fun build(context: Context): FinanzasDatabase =
            Room.databaseBuilder(context.applicationContext, FinanzasDatabase::class.java, DATABASE_NAME)
                .addMigrations(*ALL_MIGRATIONS)
                .build()
    }
}
