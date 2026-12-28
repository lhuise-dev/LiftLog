package com.sixeven.liftlog.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sixeven.liftlog.data.model.Routine
import com.sixeven.liftlog.data.model.RoutineExercise

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toModel(exercises: List<RoutineExercise>) = Routine(
        id = id,
        name = name,
        notes = notes,
        exercises = exercises.sortedBy { it.position },
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

@Entity(
    tableName = "routine_exercises",
    primaryKeys = ["routineId", "exerciseSlug"],
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("routineId")]
)
data class RoutineExerciseEntity(
    val routineId: String,
    val exerciseSlug: String,
    val exerciseName: String,
    val position: Int,
    val targetSets: Int,
    val targetReps: Int
) {
    fun toModel() = RoutineExercise(
        exerciseSlug = exerciseSlug,
        exerciseName = exerciseName,
        position = position,
        targetSets = targetSets,
        targetReps = targetReps
    )
}
