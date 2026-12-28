package com.sixeven.liftlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RankTierDao {
    @Query("SELECT * FROM rank_tiers ORDER BY sortOrder")
    fun observeAll(): Flow<List<RankTierEntity>>

    @Query("SELECT * FROM rank_tiers ORDER BY sortOrder")
    suspend fun getAll(): List<RankTierEntity>

    @Query("SELECT COUNT(*) FROM rank_tiers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(tiers: List<RankTierEntity>)
}
