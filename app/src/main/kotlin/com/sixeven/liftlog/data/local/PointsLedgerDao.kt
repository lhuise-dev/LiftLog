package com.sixeven.liftlog.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PointsLedgerDao {
    @Query("SELECT * FROM points_ledger ORDER BY createdAt DESC, id")
    fun observeAll(): Flow<List<PointsLedgerEntity>>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM points_ledger")
    fun observeTotalPoints(): Flow<Int>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM points_ledger")
    suspend fun getTotalPoints(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(entries: List<PointsLedgerEntity>)

    @Query("DELETE FROM points_ledger")
    suspend fun deleteAll()
}
