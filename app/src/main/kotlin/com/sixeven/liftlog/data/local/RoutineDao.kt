package com.sixeven.liftlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    @Transaction
    @Query("SELECT * FROM routines ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<RoutineWithExercises>>

    @Transaction
    @Query("SELECT * FROM routines WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): RoutineWithExercises?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(routine: RoutineEntity)

    @Update
    suspend fun update(routine: RoutineEntity)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun deleteExercises(routineId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveExercises(exercises: List<RoutineExerciseEntity>)

    @Query("DELETE FROM routines WHERE id = :id")
    suspend fun delete(id: String)
}
