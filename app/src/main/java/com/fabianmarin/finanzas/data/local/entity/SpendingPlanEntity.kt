package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.model.SpendingPlan
import java.time.LocalDate
import kotlinx.serialization.Serializable

/** Plan "que rinda la plata": un monto que debe alcanzar entre dos fechas. */
@Entity(tableName = "spending_plans")
@Serializable
data class SpendingPlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "start_epoch_day") val startEpochDay: Long,
    @ColumnInfo(name = "end_epoch_day") val endEpochDay: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

fun SpendingPlanEntity.toDomain() = SpendingPlan(
    id = id,
    name = name,
    amountCents = amountCents,
    startDate = LocalDate.ofEpochDay(startEpochDay),
    endDate = LocalDate.ofEpochDay(endEpochDay),
)
