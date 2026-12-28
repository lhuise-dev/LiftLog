package com.sixeven.liftlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.sixeven.liftlog.data.model.BodyMeasurement
import kotlinx.coroutines.flow.Flow

/** One weigh-in. The app keeps at most one per day. */
@Entity(tableName = "body_metrics", indices = [Index("recordedAt")])
data class BodyMetricEntity(
    @PrimaryKey val id: String,
    val recordedAt: Long,
    val weightKg: Double,
    val waistCm: Double?
) {
    fun toModel() = BodyMeasurement(id, recordedAt, weightKg, waistCm)
}

@Dao
interface BodyMetricDao {
    @Query("SELECT * FROM body_metrics ORDER BY recordedAt ASC")
    fun observeAll(): Flow<List<BodyMetricEntity>>

    @Query("SELECT * FROM body_metrics WHERE recordedAt >= :from AND recordedAt < :to LIMIT 1")
    suspend fun findBetween(from: Long, to: Long): BodyMetricEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entity: BodyMetricEntity)

    @Query("DELETE FROM body_metrics WHERE id = :id")
    suspend fun delete(id: String)
}
