package com.sixeven.liftlog.data.repository

import androidx.room.withTransaction
import com.sixeven.liftlog.data.local.LiftLogDatabase
import com.sixeven.liftlog.data.local.PersonalRecordDao
import com.sixeven.liftlog.data.local.PersonalRecordEntity
import com.sixeven.liftlog.data.local.PointsLedgerDao
import com.sixeven.liftlog.data.local.PointsLedgerEntity
import com.sixeven.liftlog.data.local.ProgressStateDao
import com.sixeven.liftlog.data.local.ProgressStateEntity
import com.sixeven.liftlog.data.local.ProfileDao
import com.sixeven.liftlog.data.local.RankTierDao
import com.sixeven.liftlog.data.local.WorkoutDao
import com.sixeven.liftlog.data.model.PersonalRecord
import com.sixeven.liftlog.data.model.PointsLedgerEntry
import com.sixeven.liftlog.data.model.RankTierDefaults
import com.sixeven.liftlog.domain.points.PointsCalculationResult
import com.sixeven.liftlog.domain.points.PointsCalculator
import com.sixeven.liftlog.domain.points.RankProgress
import com.sixeven.liftlog.domain.points.RankResolver
import com.sixeven.liftlog.domain.points.PrAchievement
import com.sixeven.liftlog.domain.points.PersonalRecordType
import com.sixeven.liftlog.domain.points.PointsReason
import com.sixeven.liftlog.domain.points.ScoringExercise
import com.sixeven.liftlog.domain.points.ScoringSet
import com.sixeven.liftlog.domain.points.ScoringWorkout
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class WorkoutFinishResult(
    val workoutPoints: Int,
    val totalPoints: Int,
    val rankBefore: RankProgress,
    val rankAfter: RankProgress
)

@Singleton
class ProgressRepository @Inject constructor(
    private val database: LiftLogDatabase,
    private val workoutDao: WorkoutDao,
    private val pointsLedgerDao: PointsLedgerDao,
    private val personalRecordDao: PersonalRecordDao,
    private val progressStateDao: ProgressStateDao,
    private val profileDao: ProfileDao,
    private val rankTierDao: RankTierDao
) {
    val pointsLedger: Flow<List<PointsLedgerEntry>> =
        pointsLedgerDao.observeAll().map { rows -> rows.map { it.toModel() } }
    val totalPoints: Flow<Int> = pointsLedgerDao.observeTotalPoints()
    val personalRecords: Flow<List<PersonalRecord>> =
        personalRecordDao.observeAll().map { rows -> rows.map { it.toModel() } }
    val rankTiers = rankTierDao.observeAll().map { rows ->
        rows.map { it.toModel() }.ifEmpty { RankTierDefaults.all }
    }
    val rankProgress: Flow<RankProgress> = combine(totalPoints, rankTiers) { points, tiers ->
        RankResolver.resolve(points, tiers)
    }

    suspend fun finishWorkout(workoutId: String, notes: String): WorkoutFinishResult =
        database.withTransaction {
            val workout = workoutDao.getWorkoutOnce(workoutId)
                ?: throw IllegalArgumentException("Workout no longer exists.")
            val previousPoints = pointsLedgerDao.getTotalPoints()
            val tiers = rankTierDao.getAll().map { it.toModel() }.ifEmpty {
                RankTierDefaults.all
            }
            if (workout.endedAt == null) {
                workoutDao.updateNotes(workoutId, notes.trim())
                workoutDao.finish(workoutId, System.currentTimeMillis())
            }
            val result = recalculateWithinTransaction()
            markInitialized()
            val newTotal = pointsLedgerDao.getTotalPoints()
            WorkoutFinishResult(
                workoutPoints = result.workoutPoints[workoutId] ?: 0,
                totalPoints = newTotal,
                rankBefore = RankResolver.resolve(previousPoints, tiers),
                rankAfter = RankResolver.resolve(newTotal, tiers)
            )
        }

    suspend fun recalculateAllPointsAndRecords() {
        database.withTransaction {
            recalculateWithinTransaction()
            markInitialized()
        }
    }

    suspend fun ensureInitialized() {
        if (progressStateDao.getValue(INITIALIZED_KEY) != null) return
        database.withTransaction {
            if (progressStateDao.getValue(INITIALIZED_KEY) == null) {
                recalculateWithinTransaction()
                markInitialized()
            }
        }
    }

    suspend fun deleteWorkoutAndRecalculate(workoutId: String) {
        database.withTransaction {
            workoutDao.delete(workoutId)
            recalculateWithinTransaction()
            markInitialized()
        }
    }

    suspend fun updatePastSetAndRecalculate(
        workoutId: String,
        setId: String,
        weightKg: Double,
        reps: Int
    ) {
        require(weightKg.isFinite() && weightKg >= 0.0) { "Weight must be non-negative." }
        require(reps >= 0) { "Reps must be non-negative." }
        database.withTransaction {
            val workout = workoutDao.getWorkoutOnce(workoutId)
                ?: throw IllegalArgumentException("Workout no longer exists.")
            require(workout.endedAt != null) { "Only finished workouts can be edited." }
            val set = workoutDao.getSet(setId)
                ?: throw IllegalArgumentException("Set no longer exists.")
            val setWorkout = workoutDao.getWorkoutForSet(setId)
            require(setWorkout?.id == workoutId) { "This set belongs to another workout." }
            workoutDao.updateSet(set.copy(weightKg = weightKg, reps = reps))
            recalculateWithinTransaction()
            markInitialized()
        }
    }

    private suspend fun recalculateWithinTransaction(): PointsCalculationResult {
        val finished = workoutDao.getFinishedWorkouts()
        val scoringWorkouts = finished.map { relation ->
            val session = relation.toSession()
            ScoringWorkout(
                id = session.workout.id,
                startedAt = session.workout.startedAt,
                endedAt = session.workout.endedAt,
                exercises = session.exercises.map { exercise ->
                    ScoringExercise(
                        slug = exercise.exerciseSlug,
                        name = exercise.exerciseName,
                        sets = exercise.sets.map { set ->
                            ScoringSet(
                                setNumber = set.setNumber,
                                weightKg = set.weightKg,
                                reps = set.reps,
                                type = set.setType,
                                isCompleted = set.isCompleted
                            )
                        }
                    )
                }
            )
        }
        val weeklyGoal = profileDao.getProfile()?.weeklyGoal ?: 3
        val result = PointsCalculator.calculate(scoringWorkouts, weeklyGoal)

        pointsLedgerDao.deleteAll()
        pointsLedgerDao.saveAll(result.awards.map { award ->
            PointsLedgerEntity(
                id = award.id,
                amount = award.amount,
                reason = award.reason.name,
                workoutId = award.workoutId,
                description = award.description,
                createdAt = award.createdAt
            )
        })
        personalRecordDao.deleteAll()
        personalRecordDao.saveAll(result.prDetection.currentRecords.map { it.toEntity() })
        result.workoutPoints.forEach { (id, points) ->
            workoutDao.updatePointsEarned(id, points)
        }
        return result
    }

    private suspend fun markInitialized() {
        progressStateDao.save(ProgressStateEntity(INITIALIZED_KEY, "true"))
    }

    private fun PointsLedgerEntity.toModel() = PointsLedgerEntry(
        id = id,
        amount = amount,
        reason = PointsReason.valueOf(reason),
        workoutId = workoutId,
        description = description,
        createdAt = createdAt
    )

    private fun PersonalRecordEntity.toModel() = PersonalRecord(
        exerciseSlug = exerciseSlug,
        exerciseName = exerciseName,
        type = PersonalRecordType.valueOf(type),
        value = value,
        weightKg = weightKg,
        workoutId = workoutId,
        achievedAt = achievedAt
    )

    private fun PrAchievement.toEntity() = PersonalRecordEntity(
        exerciseSlug = exerciseSlug,
        exerciseName = exerciseName,
        type = type.name,
        value = value,
        weightKg = weightKg,
        workoutId = workoutId,
        achievedAt = achievedAt
    )

    private companion object {
        const val INITIALIZED_KEY = "history_points_recalculated"
    }
}
