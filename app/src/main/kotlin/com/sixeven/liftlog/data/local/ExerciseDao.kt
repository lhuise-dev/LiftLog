package com.sixeven.liftlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE isCustom = 0 ORDER BY name COLLATE NOCASE")
    fun observeCatalog(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE isCustom = 1 ORDER BY name COLLATE NOCASE")
    fun observeCustomExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE slug = :slug LIMIT 1")
    fun observeBySlug(slug: String): Flow<ExerciseEntity?>

    @Query("SELECT * FROM exercises WHERE slug = :slug LIMIT 1")
    suspend fun findBySlug(slug: String): ExerciseEntity?

    @Query("SELECT COUNT(*) FROM exercises WHERE isCustom = 0")
    suspend fun catalogCount(): Int

    @Query("DELETE FROM exercises WHERE isCustom = 0")
    suspend fun deleteCatalog()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(exercises: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustom(exercise: ExerciseEntity)
}
