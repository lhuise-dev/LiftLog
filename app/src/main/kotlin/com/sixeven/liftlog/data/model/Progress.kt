package com.sixeven.liftlog.data.model

import com.sixeven.liftlog.domain.points.PersonalRecordType
import com.sixeven.liftlog.domain.points.PointsReason

data class PointsLedgerEntry(
    val id: String,
    val amount: Int,
    val reason: PointsReason,
    val workoutId: String?,
    val description: String,
    val createdAt: Long
)

data class PersonalRecord(
    val exerciseSlug: String,
    val exerciseName: String,
    val type: PersonalRecordType,
    val value: Double,
    val weightKg: Double?,
    val workoutId: String,
    val achievedAt: Long
)
