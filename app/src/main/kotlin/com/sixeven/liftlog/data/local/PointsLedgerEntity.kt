package com.sixeven.liftlog.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sixeven.liftlog.domain.points.PointsReason

@Entity(
    tableName = "points_ledger",
    indices = [Index("workoutId"), Index("createdAt")]
)
data class PointsLedgerEntity(
    @PrimaryKey val id: String,
    val amount: Int,
    val reason: String,
    val workoutId: String?,
    val description: String,
    val createdAt: Long
) {
    fun reasonValue() = PointsReason.valueOf(reason)
}

@Entity(
    tableName = "personal_records",
    primaryKeys = ["exerciseSlug", "type"],
    indices = [Index("workoutId")]
)
data class PersonalRecordEntity(
    val exerciseSlug: String,
    val exerciseName: String,
    val type: String,
    val value: Double,
    val weightKg: Double?,
    val workoutId: String,
    val achievedAt: Long
)
