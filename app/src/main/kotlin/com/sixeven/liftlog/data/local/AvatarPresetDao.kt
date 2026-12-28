package com.sixeven.liftlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AvatarPresetDao {
    @Query("SELECT * FROM avatar_presets ORDER BY sortOrder, name")
    fun observeAll(): Flow<List<AvatarPresetEntity>>

    @Query("SELECT * FROM avatar_presets WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AvatarPresetEntity?

    @Query("SELECT COUNT(*) FROM avatar_presets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBundled(presets: List<AvatarPresetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(preset: AvatarPresetEntity)
}
