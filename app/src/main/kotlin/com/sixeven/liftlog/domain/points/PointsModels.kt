package com.sixeven.liftlog.domain.points

import com.sixeven.liftlog.data.model.SetType

enum class PersonalRecordType {
    MAX_WEIGHT,
    EST_1RM,
    MAX_REPS,
    VOLUME
}

enum class PointsReason {
    WORKOUT_COMPLETE,
    WORKING_SET,
    PERSONAL_RECORD,
    FIRST_WORKOUT,
    WEEKLY_GOAL,
    WEEKLY_STREAK
}

data class ScoringSet(
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val type: SetType,
    val isCompleted: Boolean
)

data class ScoringExercise(
    val slug: String,
    val name: String,
    val sets: List<ScoringSet>
)

data class ScoringWorkout(
    val id: String,
    val startedAt: Long,
    val endedAt: Long?,
    val exercises: List<ScoringExercise>
)

data class PrAchievement(
    val exerciseSlug: String,
    val exerciseName: String,
    val type: PersonalRecordType,
    val value: Double,
    val weightKg: Double?,
    val workoutId: String,
    val achievedAt: Long
)

data class PrDetectionResult(
    val achievementsByWorkout: Map<String, List<PrAchievement>>,
    val currentRecords: List<PrAchievement>
)

data class PointsAward(
    val id: String,
    val workoutId: String,
    val amount: Int,
    val reason: PointsReason,
    val description: String,
    val createdAt: Long
)

data class PointsCalculationResult(
    val awards: List<PointsAward>,
    val workoutPoints: Map<String, Int>,
    val prDetection: PrDetectionResult
)
