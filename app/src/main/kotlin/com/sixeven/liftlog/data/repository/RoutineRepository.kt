package com.sixeven.liftlog.data.repository

import androidx.room.withTransaction
import com.sixeven.liftlog.data.local.RoutineDao
import com.sixeven.liftlog.data.local.RoutineEntity
import com.sixeven.liftlog.data.local.RoutineExerciseEntity
import com.sixeven.liftlog.data.local.LiftLogDatabase
import com.sixeven.liftlog.data.model.Routine
import com.sixeven.liftlog.data.model.RoutineExercise
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class RoutineRepository @Inject constructor(
    private val database: LiftLogDatabase,
    private val routineDao: RoutineDao
) {
    val routines: Flow<List<Routine>> =
        routineDao.observeAll().map { routines -> routines.map { it.toModel() } }

    suspend fun getRoutine(id: String): Routine? = routineDao.getById(id)?.toModel()

    suspend fun saveRoutine(
        id: String?,
        name: String,
        notes: String,
        exercises: List<RoutineExercise>
    ): String {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Routine name is required." }
        require(exercises.isNotEmpty()) { "Add at least one exercise to the routine." }
        require(exercises.all { it.targetSets in 1..20 && it.targetReps in 1..100 }) {
            "Target sets must be 1–20 and target reps must be 1–100."
        }

        val now = System.currentTimeMillis()
        val routineId = id ?: UUID.randomUUID().toString()
        database.withTransaction {
            val existing = id?.let { routineDao.getById(it)?.routine }
            val entity = RoutineEntity(
                id = routineId,
                name = cleanName,
                notes = notes.trim(),
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
            if (existing == null) {
                routineDao.save(entity)
            } else {
                routineDao.update(entity)
            }
            routineDao.deleteExercises(routineId)
            routineDao.saveExercises(
                exercises.mapIndexed { index, exercise ->
                    RoutineExerciseEntity(
                        routineId = routineId,
                        exerciseSlug = exercise.exerciseSlug,
                        exerciseName = exercise.exerciseName,
                        position = index,
                        targetSets = exercise.targetSets,
                        targetReps = exercise.targetReps
                    )
                }
            )
        }
        return routineId
    }

    suspend fun deleteRoutine(id: String) {
        routineDao.delete(id)
    }
}
