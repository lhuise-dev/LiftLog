package com.sixeven.liftlog.data.repository

import androidx.room.withTransaction
import com.sixeven.liftlog.data.local.ExerciseDao
import com.sixeven.liftlog.data.local.LiftLogDatabase
import com.sixeven.liftlog.data.local.RoutineDao
import com.sixeven.liftlog.data.local.SetEntity
import com.sixeven.liftlog.data.local.WorkoutDao
import com.sixeven.liftlog.data.local.WorkoutEntity
import com.sixeven.liftlog.data.local.WorkoutExerciseEntity
import com.sixeven.liftlog.data.local.WorkoutWithExercises
import com.sixeven.liftlog.data.model.PreviousSet
import com.sixeven.liftlog.data.model.RoutineExercise
import com.sixeven.liftlog.data.model.SetType
import com.sixeven.liftlog.data.model.WorkoutSession
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class WorkoutRepository @Inject constructor(
    private val database: LiftLogDatabase,
    private val workoutDao: WorkoutDao,
    private val routineDao: RoutineDao,
    private val exerciseDao: ExerciseDao
) {
    val activeWorkoutId: Flow<String?> = workoutDao.observeActiveId()
    val activeWorkout: Flow<WorkoutSession?> = workoutDao.observeActive().asSession()
    val history: Flow<List<WorkoutSession>> =
        workoutDao.observeHistory().map { sessions -> sessions.map { it.toSession() } }

    fun observeWorkout(id: String): Flow<WorkoutSession?> =
        workoutDao.observeById(id).asSession()

    suspend fun startWorkout(routineId: String? = null): String {
        val routine = routineId?.let { routineDao.getById(it)?.toModel() }
        if (routineId != null && routine == null) {
            throw IllegalArgumentException("The selected routine no longer exists.")
        }
        val now = System.currentTimeMillis()
        val workout = WorkoutEntity(
            id = UUID.randomUUID().toString(),
            routineId = routineId,
            startedAt = now,
            endedAt = null,
            notes = "",
            pointsEarned = 0
        )
        var workoutId = workout.id
        database.withTransaction {
            val current = workoutDao.getActiveWorkoutId()
            if (current != null) {
                workoutId = current
                return@withTransaction
            }
            workoutDao.insert(workout)
            routine?.exercises?.forEachIndexed { index, exercise ->
                addExerciseRows(workout.id, exercise.exerciseSlug, exercise.exerciseName, index)
                val exerciseRow = workoutDao.getExercise(workout.id, exercise.exerciseSlug)
                    ?: throw IllegalStateException("Could not create routine exercise.")
                repeat(exercise.targetSets) { setIndex ->
                    workoutDao.insertSet(
                        SetEntity(
                            id = UUID.randomUUID().toString(),
                            workoutExerciseId = exerciseRow.id,
                            setNumber = setIndex + 1,
                            weightKg = 0.0,
                            reps = exercise.targetReps,
                            setType = SetType.WORKING.name,
                            isCompleted = false
                        )
                    )
                }
            }
        }
        return workoutId
    }

    suspend fun addExercise(workoutId: String, exerciseSlug: String) {
        val exercise = exerciseDao.findBySlug(exerciseSlug)
            ?: throw IllegalArgumentException("Exercise is not available offline.")
        database.withTransaction {
            if (workoutDao.getExercise(workoutId, exerciseSlug) != null) return@withTransaction
            val position = workoutDao.exerciseCount(workoutId)
            addExerciseRows(workoutId, exerciseSlug, exercise.name, position)
            val row = workoutDao.getExercise(workoutId, exerciseSlug)
                ?: throw IllegalStateException("Could not add the exercise.")
            workoutDao.insertSet(
                SetEntity(
                    id = UUID.randomUUID().toString(),
                    workoutExerciseId = row.id,
                    setNumber = 1,
                    weightKg = 0.0,
                    reps = 8,
                    setType = SetType.WORKING.name,
                    isCompleted = false
                )
            )
        }
    }

    /**
     * Adds [exerciseSlug] with [targetSets] pre-filled sets of [targetReps] to the
     * active workout, starting a new workout first if none is in progress.
     * Returns the id of the workout the exercise is in.
     */
    suspend fun addExerciseToActiveWorkout(
        exerciseSlug: String,
        targetSets: Int,
        targetReps: Int
    ): String {
        require(targetSets in 1..20) { "Choose between 1 and 20 sets." }
        require(targetReps in 1..999) { "Choose a valid rep target." }
        val exercise = exerciseDao.findBySlug(exerciseSlug)
            ?: throw IllegalArgumentException("Exercise is not available offline.")
        var workoutId = ""
        database.withTransaction {
            workoutId = workoutDao.getActiveWorkoutId() ?: UUID.randomUUID().toString().also { id ->
                workoutDao.insert(
                    WorkoutEntity(
                        id = id,
                        routineId = null,
                        startedAt = System.currentTimeMillis(),
                        endedAt = null,
                        notes = "",
                        pointsEarned = 0
                    )
                )
            }
            if (workoutDao.getExercise(workoutId, exerciseSlug) != null) return@withTransaction
            addExerciseRows(workoutId, exerciseSlug, exercise.name, workoutDao.exerciseCount(workoutId))
            val row = workoutDao.getExercise(workoutId, exerciseSlug)
                ?: throw IllegalStateException("Could not add the exercise.")
            repeat(targetSets) { index ->
                workoutDao.insertSet(
                    SetEntity(
                        id = UUID.randomUUID().toString(),
                        workoutExerciseId = row.id,
                        setNumber = index + 1,
                        weightKg = 0.0,
                        reps = targetReps,
                        setType = SetType.WORKING.name,
                        isCompleted = false
                    )
                )
            }
        }
        return workoutId
    }

    suspend fun addSet(workoutExerciseId: String) {
        database.withTransaction {
            val previous = workoutDao.getLastSet(workoutExerciseId)
            workoutDao.insertSet(
                SetEntity(
                    id = UUID.randomUUID().toString(),
                    workoutExerciseId = workoutExerciseId,
                    setNumber = (previous?.setNumber ?: 0) + 1,
                    weightKg = previous?.weightKg ?: 0.0,
                    reps = previous?.reps ?: 8,
                    setType = previous?.setType ?: SetType.WORKING.name,
                    isCompleted = false
                )
            )
        }
    }

    suspend fun updateSetWeight(setId: String, weightKg: Double) {
        require(weightKg.isFinite() && weightKg >= 0.0) { "Weight must be a positive number." }
        val set = workoutDao.getSet(setId) ?: return
        workoutDao.updateSet(set.copy(weightKg = weightKg))
    }

    suspend fun updateSetReps(setId: String, reps: Int) {
        require(reps >= 0) { "Reps cannot be negative." }
        val set = workoutDao.getSet(setId) ?: return
        workoutDao.updateSet(set.copy(reps = reps))
    }

    suspend fun updateSetType(setId: String, type: SetType) {
        val set = workoutDao.getSet(setId) ?: return
        workoutDao.updateSet(set.copy(setType = type.name))
    }

    suspend fun setCompleted(setId: String, completed: Boolean) {
        val set = workoutDao.getSet(setId) ?: return
        workoutDao.updateSet(set.copy(isCompleted = completed))
    }

    suspend fun previousSets(exerciseSlug: String, currentWorkoutId: String): List<PreviousSet> =
        workoutDao.getPreviousSetNumbers(exerciseSlug, currentWorkoutId).map {
            PreviousSet(
                setNumber = it.setNumber,
                weightKg = it.weightKg,
                reps = it.reps,
                setType = runCatching { SetType.valueOf(it.setType) }.getOrDefault(SetType.WORKING),
                isCompleted = it.isCompleted
            )
        }

    suspend fun finishWorkout(id: String, notes: String) {
        val session = workoutDao.getWorkoutOnce(id)
            ?: throw IllegalArgumentException("Workout no longer exists.")
        if (session.endedAt != null) return
        database.withTransaction {
            workoutDao.updateNotes(id, notes.trim())
            workoutDao.finish(id, System.currentTimeMillis())
        }
    }

    suspend fun updateNotes(id: String, notes: String) {
        workoutDao.updateNotes(id, notes.trim())
    }

    suspend fun deleteWorkout(id: String) {
        workoutDao.delete(id)
    }

    private suspend fun addExerciseRows(
        workoutId: String,
        slug: String,
        name: String,
        position: Int
    ) {
        workoutDao.insertExercise(
            WorkoutExerciseEntity(
                id = UUID.randomUUID().toString(),
                workoutId = workoutId,
                exerciseSlug = slug,
                exerciseName = name,
                position = position
            )
        )
    }
}

private fun Flow<WorkoutWithExercises?>.asSession(): Flow<WorkoutSession?> =
    map { it?.toSession() }
