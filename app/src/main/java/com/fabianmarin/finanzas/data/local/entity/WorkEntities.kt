package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.work.DayMark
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
    /** Día en que pagan (1 = lunes … 7 = domingo), o null si no hay día fijo. */
    @ColumnInfo(name = "pay_day", defaultValue = "6") val payDay: Int? = DayOfWeek.SATURDAY.value,
    @ColumnInfo(name = "auto_plan", defaultValue = "1") val autoPlan: Boolean = true,
    @ColumnInfo(defaultValue = "1") val reminders: Boolean = true,
    /** Desde cuándo se lleva la cuenta (lunes de la semana en que se configuró). */
    @ColumnInfo(name = "start_epoch_day") val startEpochDay: Long? = null,
    /** Meta a la que va una parte de cada pago; si se borra la meta no se aparta nada. */
    @ColumnInfo(name = "savings_goal_id") val savingsGoalId: Long? = null,
    @ColumnInfo(name = "savings_percent", defaultValue = "0") val savingsPercent: Int = 0,
) {
    fun toDomain() = WorkProfile(
        settings = WorkSettings(dailyRateCents, usualDays.toDays(), startEpochDay?.let(LocalDate::ofEpochDay)),
        categoryId = categoryId,
        accountId = accountId,
        payDay = payDay?.let(DayOfWeek::of),
        autoPlan = autoPlan,
        reminders = reminders,
        savingsGoalId = savingsGoalId,
        savingsPercent = savingsPercent,
    )

    companion object {
        const val SINGLE_ID = 1L

        fun from(profile: WorkProfile) = WorkProfileEntity(
            dailyRateCents = profile.settings.dailyRateCents,
            usualDays = profile.settings.usualDays.toMask(),
            categoryId = profile.categoryId,
            accountId = profile.accountId,
            payDay = profile.payDay?.value,
            autoPlan = profile.autoPlan,
            reminders = profile.reminders,
            startEpochDay = profile.settings.startDate?.toEpochDay(),
            savingsGoalId = profile.savingsGoalId,
            savingsPercent = profile.savingsPercent,
        )

        fun Set<DayOfWeek>.toMask(): Int = fold(0) { mask, day -> mask or (1 shl (day.value - 1)) }

        fun Int.toDays(): Set<DayOfWeek> = DayOfWeek.entries.filterTo(LinkedHashSet()) { this and (1 shl (it.value - 1)) != 0 }
    }
}

/** Un día en que el usuario dijo algo: trabajó un sábado, faltó un martes, hizo medio día... */
@Entity(tableName = "work_days")
@Serializable
data class WorkDayEntity(
    @PrimaryKey @ColumnInfo(name = "epoch_day") val epochDay: Long,
    val worked: Boolean,
    /** Lo que se pagó ese día si fue distinto a la tarifa; null usa la tarifa. */
    @ColumnInfo(name = "amount_cents") val amountCents: Long? = null,
    val note: String? = null,
) {
    fun toDomain() = DayMark(worked, amountCents, note)

    companion object {
        fun from(date: LocalDate, mark: DayMark) = WorkDayEntity(date.toEpochDay(), mark.worked, mark.amountCents, mark.note)
    }
}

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
        ForeignKey(
            entity = SpendingPlanEntity::class,
            parentColumns = ["id"],
            childColumns = ["plan_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("transaction_id", unique = true), Index("plan_id")],
)
@Serializable
data class WorkPaymentEntity(
    /** Lunes de la semana pagada. */
    @PrimaryKey @ColumnInfo(name = "week_start_epoch_day") val weekStartEpochDay: Long,
    @ColumnInfo(name = "transaction_id") val transactionId: Long,
    /** Plan "que rinda" que se creó con este pago, si se creó uno. */
    @ColumnInfo(name = "plan_id") val planId: Long? = null,
    /** Abono a la meta de ahorro que se hizo con este pago, si se hizo uno. */
    @ColumnInfo(name = "contribution_id") val contributionId: Long? = null,
)

/** Pago de una semana con el monto y la fecha del ingreso que lo registró. */
data class WorkPaymentRow(
    @ColumnInfo(name = "week_start_epoch_day") val weekStartEpochDay: Long,
    @ColumnInfo(name = "transaction_id") val transactionId: Long,
    @ColumnInfo(name = "plan_id") val planId: Long?,
    @ColumnInfo(name = "contribution_id") val contributionId: Long?,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    @ColumnInfo(name = "saved_cents") val savedCents: Long?,
) {
    val weekStart: LocalDate get() = LocalDate.ofEpochDay(weekStartEpochDay)
    val paidOn: LocalDate get() = LocalDate.ofEpochDay(epochDay)
}
