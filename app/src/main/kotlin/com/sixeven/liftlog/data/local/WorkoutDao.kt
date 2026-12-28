package com.sixeven.liftlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Transaction
    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<WorkoutWithExercises?>

    @Transaction
    @Query("SELECT * FROM workouts WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActive(): Flow<WorkoutWithExercises?>

    @Query("SELECT id FROM workouts WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveId(): Flow<String?>

    @Query("SELECT id FROM workouts WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveWorkoutId(): String?

    @Query("SELECT * FROM workouts WHERE id = :id LIMIT 1")
    suspend fun getWorkoutOnce(id: String): WorkoutEntity?

    @Transaction
    @Query("SELECT * FROM workouts WHERE endedAt IS NOT NULL ORDER BY startedAt DESC")
    fun observeHistory(): Flow<List<WorkoutWithExercises>>

    @Transaction
    @Query("SELECT * FROM workouts WHERE endedAt IS NOT NULL ORDER BY endedAt, id")
    suspend fun getFinishedWorkouts(): List<WorkoutWithExercises>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(workout: WorkoutEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExercise(exercise: WorkoutExerciseEntity)

    @Query(
        "SELECT * FROM workout_exercises WHERE workoutId = :workoutId " +
            "AND exerciseSlug = :exerciseSlug LIMIT 1"
    )
    suspend fun getExercise(workoutId: String, exerciseSlug: String): WorkoutExerciseEntity?

    @Query("SELECT * FROM workout_exercises WHERE id = :id LIMIT 1")
    suspend fun getExerciseById(id: String): WorkoutExerciseEntity?

    @Query("SELECT COUNT(*) FROM workout_exercises WHERE workoutId = :workoutId")
    suspend fun exerciseCount(workoutId: String): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSet(set: SetEntity)

    @Update
    suspend fun updateSet(set: SetEntity)

    @Query("SELECT * FROM logged_sets WHERE id = :id LIMIT 1")
    suspend fun getSet(id: String): SetEntity?

    @Query(
        """
        SELECT workouts.* FROM workouts
        JOIN workout_exercises ON workout_exercises.workoutId = workouts.id
        JOIN logged_sets ON logged_sets.workoutExerciseId = workout_exercises.id
        WHERE logged_sets.id = :setId
        LIMIT 1
        """
    )
    suspend fun getWorkoutForSet(setId: String): WorkoutEntity?

    @Query(
        "SELECT * FROM logged_sets WHERE workoutExerciseId = :exerciseId " +
            "ORDER BY setNumber DESC LIMIT 1"
    )
    suspend fun getLastSet(exerciseId: String): SetEntity?

    @Query("SELECT * FROM logged_sets WHERE workoutExerciseId = :exerciseId ORDER BY setNumber")
    suspend fun getSets(exerciseId: String): List<SetEntity>

    @Query(
        """
        SELECT s.setNumber, s.weightKg, s.reps, s.setType, s.isCompleted
        FROM logged_sets s
        JOIN workout_exercises we ON we.id = s.workoutExerciseId
        WHERE we.exerciseSlug = :exerciseSlug
          AND we.workoutId = (
              SELECT w.id
              FROM workouts w
              JOIN workout_exercises prev ON prev.workoutId = w.id
              WHERE prev.exerciseSlug = :exerciseSlug
                AND w.endedAt IS NOT NULL
                AND w.id != :currentWorkoutId
              ORDER BY w.endedAt DESC
              LIMIT 1
          )
        ORDER BY s.setNumber
        """
    )
    suspend fun getPreviousSetNumbers(
        exerciseSlug: String,
        currentWorkoutId: String
    ): List<PreviousSetProjection>

    @Query("UPDATE workouts SET endedAt = :endedAt WHERE id = :id")
    suspend fun finish(id: String, endedAt: Long)

    @Query("UPDATE workouts SET notes = :notes WHERE id = :id")
    suspend fun updateNotes(id: String, notes: String)

    @Query("UPDATE workouts SET pointsEarned = :points WHERE id = :id")
    suspend fun updatePointsEarned(id: String, points: Int)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun delete(id: String)
}
