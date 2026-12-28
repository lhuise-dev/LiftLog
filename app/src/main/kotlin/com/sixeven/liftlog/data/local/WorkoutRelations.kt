package com.sixeven.liftlog.data.local

import androidx.room.Embedded
import androidx.room.Relation
import com.sixeven.liftlog.data.model.Routine
import com.sixeven.liftlog.data.model.WorkoutSession

data class WorkoutExerciseWithSets(
    @Embedded val exercise: WorkoutExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "workoutExerciseId")
    val sets: List<SetEntity>
)

data class WorkoutWithExercises(
    @Embedded val workout: WorkoutEntity,
    @Relation(
        entity = WorkoutExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "workoutId"
    )
    val exercises: List<WorkoutExerciseWithSets>
) {
    fun toSession() = WorkoutSession(
        workout = workout.toModel(),
        exercises = exercises.sortedBy { it.exercise.position }.map { exercise ->
            com.sixeven.liftlog.data.model.WorkoutExerciseSession(
                id = exercise.exercise.id,
                exerciseSlug = exercise.exercise.exerciseSlug,
                exerciseName = exercise.exercise.exerciseName,
                position = exercise.exercise.position,
                sets = exercise.sets.sortedBy { it.setNumber }.map { set ->
                    com.sixeven.liftlog.data.model.LoggedSet(
                        id = set.id,
                        workoutExerciseId = set.workoutExerciseId,
                        setNumber = set.setNumber,
                        weightKg = set.weightKg,
                        reps = set.reps,
                        setType = com.sixeven.liftlog.data.model.SetType.valueOf(set.setType),
                        isCompleted = set.isCompleted
                    )
                }
            )
        }
    )
}

data class RoutineWithExercises(
    @Embedded val routine: RoutineEntity,
    @Relation(parentColumn = "id", entityColumn = "routineId")
    val exercises: List<RoutineExerciseEntity>
) {
    fun toModel() = routine.toModel(exercises.map { it.toModel() })
}

data class PreviousSetProjection(
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val setType: String,
    val isCompleted: Boolean
)
