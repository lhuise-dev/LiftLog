package com.sixeven.liftlog.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sixeven.liftlog.data.model.Workout

@Entity(
    tableName = "workouts",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("routineId"), Index("endedAt")]
)
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val routineId: String?,
    val startedAt: Long,
    val endedAt: Long?,
    val notes: String,
    val pointsEarned: Int
) {
    fun toModel() = Workout(
        id = id,
        routineId = routineId,
        startedAt = startedAt,
        endedAt = endedAt,
        notes = notes,
        pointsEarned = pointsEarned
    )
}

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutId")]
)
data class WorkoutExerciseEntity(
    @PrimaryKey val id: String,
    val workoutId: String,
    val exerciseSlug: String,
    val exerciseName: String,
    val position: Int
)

@Entity(
    tableName = "logged_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutExerciseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workoutExerciseId")]
)
data class SetEntity(
    @PrimaryKey val id: String,
    val workoutExerciseId: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val setType: String,
    val isCompleted: Boolean
)
