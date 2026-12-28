package com.sixeven.liftlog.data.repository

import com.sixeven.liftlog.data.local.BodyMetricDao
import com.sixeven.liftlog.data.local.BodyMetricEntity
import com.sixeven.liftlog.data.model.BodyMeasurement
import com.sixeven.liftlog.domain.body.BodyInput
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class BodyRepository @Inject constructor(
    private val bodyMetricDao: BodyMetricDao
) {
    /** Oldest first. */
    val measurements: Flow<List<BodyMeasurement>> =
        bodyMetricDao.observeAll().map { rows -> rows.map { it.toModel() } }

    /**
     * Saves today's weigh-in. Logging again on the same day replaces it, and a
     * missing waist keeps the one already logged that day.
     */
    suspend fun logWeight(
        weightKg: Double,
        waistCm: Double?,
        date: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ) {
        require(weightKg.isFinite() && weightKg in 20.0..400.0) { "Enter a weight between 20 and 400 kg." }
        require(waistCm == null || (waistCm.isFinite() && waistCm in BodyInput.WAIST_RANGE_CM)) { "Enter a waist between 50 and 200 cm." }
        val start = date.atStartOfDay(zone).toInstant().toEpochMilli()
        val end = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val existing = bodyMetricDao.findBetween(start, end)
        val now = System.currentTimeMillis()
        val at = if (date == LocalDate.now(zone)) now else start + 12 * 60 * 60 * 1000L
        bodyMetricDao.save(
            BodyMetricEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                recordedAt = at,
                weightKg = weightKg,
                waistCm = waistCm ?: existing?.waistCm
            )
        )
    }

    suspend fun delete(id: String) = bodyMetricDao.delete(id)
}
