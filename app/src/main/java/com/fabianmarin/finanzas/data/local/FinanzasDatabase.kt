package com.fabianmarin.finanzas.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fabianmarin.finanzas.data.local.dao.BudgetDao
import com.fabianmarin.finanzas.data.local.dao.CategoryDao
import com.fabianmarin.finanzas.data.local.dao.SpendingPlanDao
import com.fabianmarin.finanzas.data.local.dao.TransactionDao
import com.fabianmarin.finanzas.data.local.entity.BudgetEntity
import com.fabianmarin.finanzas.data.local.entity.CategoryEntity
import com.fabianmarin.finanzas.data.local.entity.SpendingPlanEntity
import com.fabianmarin.finanzas.data.local.entity.TransactionEntity

@Database(
    entities = [CategoryEntity::class, TransactionEntity::class, BudgetEntity::class, SpendingPlanEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class FinanzasDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun spendingPlanDao(): SpendingPlanDao

    companion object {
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

        fun build(context: Context): FinanzasDatabase =
            Room.databaseBuilder(context.applicationContext, FinanzasDatabase::class.java, DATABASE_NAME)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
