package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.work.WorkProfile
import com.fabianmarin.finanzas.domain.work.WorkSettings
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Configuración de "Mi trabajo". Hay una sola fila (id = 1). */
@Entity(
    tableName = "work_profile",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("category_id"), Index("account_id")],
)
@Serializable
data class WorkProfileEntity(
    @PrimaryKey val id: Long = SINGLE_ID,
    @ColumnInfo(name = "daily_rate_cents") val dailyRateCents: Long,
    /** Días que se trabajan normalmente: el bit 0 es el lunes y el bit 6 el domingo. */
    @ColumnInfo(name = "usual_days") val usualDays: Int,
    /** Categoría de ingreso con la que se registra el pago; null usa "Salario". */
    @ColumnInfo(name = "category_id") val categoryId: Long?,
    /** Cuenta a la que entra el pago; null usa la cuenta principal. */
    @ColumnInfo(name = "account_id") val accountId: Long?,
) {
    fun toDomain() = WorkProfile(
        settings = WorkSettings(dailyRateCents, usualDays.toDays()),
        categoryId = categoryId,
        accountId = accountId,
    )

    companion object {
        const val SINGLE_ID = 1L

        fun from(profile: WorkProfile) = WorkProfileEntity(
            dailyRateCents = profile.settings.dailyRateCents,
            usualDays = profile.settings.usualDays.toMask(),
            categoryId = profile.categoryId,
            accountId = profile.accountId,
        )

        fun Set<DayOfWeek>.toMask(): Int = fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

        fun Int.toDays(): Set<DayOfWeek> = DayOfWeek.entries.filterTo(LinkedHashSet()) { this and (1 shl (it.value - 1)) != 0 }
    }
}

/** Un día en que el usuario cambió lo que la app suponía (trabajó un sábado, faltó un martes...). */
@Entity(tableName = "work_days")
@Serializable
data class WorkDayEntity(@PrimaryKey @ColumnInfo(name = "epoch_day") val epochDay: Long, val worked: Boolean)

/** Pago recibido por una semana de trabajo; el monto vive en el ingreso que se registró. */
@Entity(
    tableName = "work_payments",
    foreignKeys = [
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transaction_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("transaction_id", unique = true)],
)
@Serializable
data class WorkPaymentEntity(
    /** Lunes de la semana pagada. */
    @PrimaryKey @ColumnInfo(name = "week_start_epoch_day") val weekStartEpochDay: Long,
    @ColumnInfo(name = "transaction_id") val transactionId: Long,
)

/** Pago de una semana con el monto y la fecha del ingreso que lo registró. */
data class WorkPaymentRow(
    @ColumnInfo(name = "week_start_epoch_day") val weekStartEpochDay: Long,
    @ColumnInfo(name = "transaction_id") val transactionId: Long,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
) {
    val weekStart: LocalDate get() = LocalDate.ofEpochDay(weekStartEpochDay)
    val paidOn: LocalDate get() = LocalDate.ofEpochDay(epochDay)
}
