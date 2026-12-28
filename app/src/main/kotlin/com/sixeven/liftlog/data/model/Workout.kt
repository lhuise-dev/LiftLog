package com.sixeven.liftlog.data.model

enum class SetType {
    WARMUP,
    WORKING,
    DROP
}

data class LoggedSet(
    val id: String,
    val workoutExerciseId: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val setType: SetType,
    val isCompleted: Boolean
)

data class WorkoutExerciseSession(
    val id: String,
    val exerciseSlug: String,
    val exerciseName: String,
    val position: Int,
    val sets: List<LoggedSet>
)

data class Workout(
    val id: String,
    val routineId: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val notes: String,
    val pointsEarned: Int
)

data class WorkoutSession(
    val workout: Workout,
    val exercises: List<WorkoutExerciseSession>
)

data class RoutineExercise(
    val exerciseSlug: String,
    val exerciseName: String,
    val position: Int,
    val targetSets: Int,
    val targetReps: Int
)

data class Routine(
    val id: String,
    val name: String,
    val notes: String,
    val exercises: List<RoutineExercise>,
    val createdAt: Long,
    val updatedAt: Long
)

data class PreviousSet(
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val setType: SetType = SetType.WORKING,
    val isCompleted: Boolean = true
)
