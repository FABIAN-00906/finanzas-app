package com.fabianmarin.finanzas.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fabianmarin.finanzas.data.local.dao.BudgetDao
import com.fabianmarin.finanzas.data.local.dao.CategoryDao
import com.fabianmarin.finanzas.data.local.dao.ScheduledPaymentDao
import com.fabianmarin.finanzas.data.local.dao.SpendingPlanDao
import com.fabianmarin.finanzas.data.local.dao.TransactionDao
import com.fabianmarin.finanzas.data.local.entity.BudgetEntity
import com.fabianmarin.finanzas.data.local.entity.CategoryEntity
import com.fabianmarin.finanzas.data.local.entity.ScheduledPaymentEntity
import com.fabianmarin.finanzas.data.local.entity.SpendingPlanEntity
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        SpendingPlanEntity::class,
        ScheduledPaymentEntity::class,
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

    companion object {
        const val VERSION = 4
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

        /** Todas las migraciones en orden, para la app y para las pruebas. */
        val ALL_MIGRATIONS: Array<Migration> get() = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)

        fun build(context: Context): FinanzasDatabase =
            Room.databaseBuilder(context.applicationContext, FinanzasDatabase::class.java, DATABASE_NAME)
                .addMigrations(*ALL_MIGRATIONS)
                .build()
    }
}
