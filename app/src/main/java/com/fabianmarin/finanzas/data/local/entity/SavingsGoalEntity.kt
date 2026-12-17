package com.fabianmarin.finanzas.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fabianmarin.finanzas.domain.goals.GoalContribution
import com.fabianmarin.finanzas.domain.goals.SavingsGoal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.serialization.Serializable

@Entity(tableName = "savings_goals")
@Serializable
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    val color: Long,
    @ColumnInfo(name = "target_cents") val targetCents: Long,
    @ColumnInfo(name = "deadline_epoch_day") val deadlineEpochDay: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "goal_contributions",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("goal_id")],
)
@Serializable
data class GoalContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "goal_id") val goalId: Long,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "epoch_day") val epochDay: Long,
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
) {
    fun toDomain() = GoalContribution(id, goalId, amountCents, LocalDate.ofEpochDay(epochDay), note)
}

/** Meta con el total ahorrado calculado en la consulta. */
data class SavingsGoalRow(
    val id: Long,
    val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    val color: Long,
    @ColumnInfo(name = "target_cents") val targetCents: Long,
    @ColumnInfo(name = "deadline_epoch_day") val deadlineEpochDay: Long?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "saved_cents") val savedCents: Long,
) {
    fun toDomain() = SavingsGoal(
        id = id,
        name = name,
        iconKey = iconKey,
        color = color,
        targetCents = targetCents,
        savedCents = savedCents,
        deadline = deadlineEpochDay?.let(LocalDate::ofEpochDay),
        createdOn = Instant.ofEpochMilli(createdAt).atZone(ZoneId.systemDefault()).toLocalDate(),
    )
}
