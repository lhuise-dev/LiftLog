package com.sixeven.liftlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "progress_state")
data class ProgressStateEntity(
    @PrimaryKey val key: String,
    val value: String
)

@Dao
interface ProgressStateDao {
    @Query("SELECT value FROM progress_state WHERE `key` = :key LIMIT 1")
    suspend fun getValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(state: ProgressStateEntity)
}
