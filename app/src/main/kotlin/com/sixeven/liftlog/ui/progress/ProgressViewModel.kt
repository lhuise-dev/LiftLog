package com.sixeven.liftlog.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.PersonalRecord
import com.sixeven.liftlog.data.model.PointsLedgerEntry
import com.sixeven.liftlog.data.model.BodyMeasurement
import com.sixeven.liftlog.data.model.Profile
import com.sixeven.liftlog.data.model.SetType
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.data.repository.BodyRepository
import com.sixeven.liftlog.domain.body.BmiCategory
import com.sixeven.liftlog.domain.body.BodyMetrics
import com.sixeven.liftlog.domain.body.TrendPoint
import com.sixeven.liftlog.domain.body.WaistRisk
import com.sixeven.liftlog.domain.strength.KG_TO_LB
import com.sixeven.liftlog.domain.strength.StrengthMath
import kotlinx.coroutines.CancellationException
import com.sixeven.liftlog.data.model.WorkoutSession
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.data.repository.ProgressRepository
import com.sixeven.liftlog.data.repository.WorkoutRepository
import com.sixeven.liftlog.domain.points.RankProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WeeklyActivity(val weekStart: LocalDate, val workoutCount: Int)

data class ExerciseProgressPoint(
    val date: Long,
    val maxWeightKg: Double,
    val estimatedOneRepMaxKg: Double,
    val volumeKg: Double
)

data class ExerciseProgress(
    val slug: String,
    val name: String,
    val points: List<ExerciseProgressPoint>
)

/** One exercise on the Strength tab. Weights are in kg. */
data class StrengthSummary(
    val slug: String,
    val name: String,
    val bestEstimatedMaxKg: Double?,
    /** Change in estimated max over the last 30 days, when there is data then. */
    val monthChangeKg: Double?,
    val bestWeightKg: Double,
    val bestReps: Int,
    val repMaxes: Map<Int, Double>,
    /** Best estimated max per session, oldest first. */
    val history: List<Double>,
    val sessions: Int,
    val lastTrainedAt: Long
)

data class BodyUiState(
    val entries: List<BodyMeasurement> = emptyList(),
    val trend: List<TrendPoint> = emptyList(),
    val latestKg: Double? = null,
    val trendKg: Double? = null,
    val startKg: Double? = null,
    val goalKg: Double? = null,
    val monthChangeKg: Double? = null,
    val heightCm: Double? = null,
    val bmi: Double? = null,
    val bmiCategory: BmiCategory? = null,
    val healthyRangeKg: ClosedFloatingPointRange<Double>? = null,
    val waistCm: Double? = null,
    val waistRatio: Double? = null,
    val waistRisk: WaistRisk? = null,
    val age: Int? = null
) {
    val isAdult: Boolean get() = age == null || age >= BodyMetrics.ADULT_AGE
}

data class PointsHistoryGroup(
    val workoutId: String?,
    val createdAt: Long,
    val entries: List<PointsLedgerEntry>
)

data class ProgressUiState(
    val rank: RankProgress? = null,
    val ledger: List<PointsLedgerEntry> = emptyList(),
    val records: List<PersonalRecord> = emptyList(),
    val exerciseProgress: List<ExerciseProgress> = emptyList(),
    val pointsHistory: List<PointsHistoryGroup> = emptyList(),
    val weeklyActivity: List<WeeklyActivity> = emptyList(),
    val currentWeekWorkouts: Int = 0,
    val weeklyGoal: Int = 3,
    val goalWeekStreak: Int = 0,
    val totalWorkouts: Int = 0,
    val unit: WeightUnit = WeightUnit.KG,
    val strength: List<StrengthSummary> = emptyList(),
    val body: BodyUiState = BodyUiState(),
    val error: String? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    progressRepository: ProgressRepository,
    workoutRepository: WorkoutRepository,
    profileRepository: ProfileRepository,
    private val bodyRepository: BodyRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                combine(
                    progressRepository.rankProgress,
                    progressRepository.pointsLedger,
                    progressRepository.personalRecords
                ) { rank, ledger, records -> Triple(rank, ledger, records) },
                combine(
                    workoutRepository.history,
                    profileRepository.profile,
                    bodyRepository.measurements
                ) { workouts, profile, measurements -> Triple(workouts, profile, measurements) }
            ) { progress, history ->
                buildState(
                    rank = progress.first,
                    ledger = progress.second,
                    records = progress.third,
                    workouts = history.first,
                    weeklyGoal = history.second?.weeklyGoal ?: 3,
                    unit = history.second?.unit ?: WeightUnit.KG
                ).copy(body = buildBody(history.third, history.second))
            }.collect { state -> _uiState.update { state.copy(error = it.error) } }
        }
    }

    private fun buildState(
        rank: RankProgress,
        ledger: List<PointsLedgerEntry>,
        records: List<PersonalRecord>,
        workouts: List<WorkoutSession>,
        weeklyGoal: Int,
        unit: WeightUnit
    ): ProgressUiState {
        val currentWeek = weekStart(LocalDate.now())
        val counts = workouts.groupingBy { workout ->
            weekStart(
                java.time.Instant.ofEpochMilli(workout.workout.endedAt ?: workout.workout.startedAt)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
            )
        }.eachCount()
        val pointEligibleCounts = workouts.asSequence()
            .filter { it.workout.pointsEarned > 0 }
            .groupingBy { workout ->
                weekStart(
                    java.time.Instant.ofEpochMilli(workout.workout.endedAt ?: workout.workout.startedAt)
                        .atZone(java.time.ZoneId.systemDefault())
                        .toLocalDate()
                )
            }
            .eachCount()
        val weeklyActivity = (7 downTo 0).map { weeksAgo ->
            val start = currentWeek.minusWeeks(weeksAgo.toLong())
            WeeklyActivity(start, counts[start] ?: 0)
        }
        val currentCount = pointEligibleCounts[currentWeek] ?: 0
        var streak = 0
        var streakWeek =
            if (currentCount >= weeklyGoal) currentWeek else currentWeek.minusWeeks(1)
        while ((pointEligibleCounts[streakWeek] ?: 0) >= weeklyGoal) {
            streak += 1
            streakWeek = streakWeek.minusWeeks(1)
        }
        return ProgressUiState(
            rank = rank,
            ledger = ledger,
            records = records,
            exerciseProgress = buildExerciseProgress(workouts),
            strength = buildStrength(workouts),
            pointsHistory = ledger.groupBy { it.workoutId }.map { (workoutId, entries) ->
                PointsHistoryGroup(
                    workoutId = workoutId,
                    createdAt = entries.maxOf { it.createdAt },
                    entries = entries
                )
            }.sortedByDescending { it.createdAt },
            weeklyActivity = weeklyActivity,
            currentWeekWorkouts = currentCount,
            weeklyGoal = weeklyGoal,
            goalWeekStreak = streak,
            totalWorkouts = workouts.size,
            unit = unit,
            isLoading = false
        )
    }

    private fun buildExerciseProgress(workouts: List<WorkoutSession>): List<ExerciseProgress> =
        workouts.asSequence()
            .filter { it.workout.endedAt != null }
            .flatMap { workout ->
                workout.exercises.asSequence().mapNotNull { exercise ->
                    val workingSets = exercise.sets.filter {
                        it.isCompleted && it.setType == com.sixeven.liftlog.data.model.SetType.WORKING
                    }
                    if (workingSets.isEmpty()) return@mapNotNull null
                    val estimatedOneRepMaxes = workingSets.filter { it.reps in 1..12 }
                        .map { it.weightKg * (1.0 + it.reps / 30.0) }
                    Triple(
                        exercise.exerciseSlug,
                        exercise.exerciseName,
                        ExerciseProgressPoint(
                            date = checkNotNull(workout.workout.endedAt),
                            maxWeightKg = workingSets.filter { it.reps >= 1 }
                                .maxOfOrNull { it.weightKg } ?: 0.0,
                            estimatedOneRepMaxKg = estimatedOneRepMaxes.maxOrNull() ?: 0.0,
                            volumeKg = workingSets.sumOf { it.weightKg * it.reps }
                        )
                    )
                }
            }
            .groupBy { it.first }
            .map { (slug, values) ->
                ExerciseProgress(
                    slug = slug,
                    name = values.first().second,
                    points = values.map { it.third }.sortedBy { it.date }
                )
            }
            .sortedBy { it.name.lowercase() }

    /** Saves a weigh-in typed in the user's unit; waist is in cm (kg users) or inches (lb users). */
    fun logWeight(weightText: String, waistText: String) {
        val unit = _uiState.value.unit
        val weight = weightText.replace(',', '.').toDoubleOrNull()
        if (weight == null || weight <= 0) {
            _uiState.update { it.copy(error = "Enter your weight.") }
            return
        }
        val waist = waistText.replace(',', '.').trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
        if (waistText.isNotBlank() && waist == null) {
            _uiState.update { it.copy(error = "Enter a valid waist size or leave it empty.") }
            return
        }
        val weightKg = if (unit == WeightUnit.LB) weight / KG_TO_LB else weight
        val waistCm = waist?.let { if (unit == WeightUnit.LB) it * CM_PER_INCH else it }
        viewModelScope.launch {
            try {
                bodyRepository.logWeight(weightKg, waistCm)
                _uiState.update { it.copy(error = null) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(error = exception.message ?: "Could not save your weight.") }
            }
        }
    }

    fun deleteMeasurement(id: String) {
        viewModelScope.launch { bodyRepository.delete(id) }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    private fun buildBody(entries: List<BodyMeasurement>, profile: Profile?): BodyUiState {
        val trend = BodyMetrics.trend(entries.map { BodyMetrics.localDate(it.recordedAt) to it.weightKg })
        val latest = entries.lastOrNull()
        val height = profile?.heightCm
        val bmi = if (latest != null && height != null) BodyMetrics.bmi(latest.weightKg, height) else null
        val waist = entries.lastOrNull { it.waistCm != null }?.waistCm
        val ratio = if (waist != null && height != null) BodyMetrics.waistToHeight(waist, height) else null
        val monthAgo = LocalDate.now().minusDays(30)
        val trendThen = trend.lastOrNull { !it.date.isAfter(monthAgo) }?.trendKg
            ?: trend.firstOrNull()?.takeIf { trend.size > 1 }?.trendKg
        return BodyUiState(
            entries = entries.asReversed(),
            trend = trend,
            latestKg = latest?.weightKg,
            trendKg = trend.lastOrNull()?.trendKg,
            startKg = entries.firstOrNull()?.weightKg,
            goalKg = profile?.goalWeightKg,
            monthChangeKg = trendThen?.let { then -> trend.last().trendKg - then },
            heightCm = height,
            bmi = bmi,
            bmiCategory = bmi?.let(BmiCategory::of),
            healthyRangeKg = height?.let(BodyMetrics::healthyWeightRange),
            waistCm = waist,
            waistRatio = ratio,
            waistRisk = ratio?.let(BodyMetrics::waistRisk),
            age = BodyMetrics.age(profile?.birthYear)
        )
    }

    private fun buildStrength(workouts: List<WorkoutSession>): List<StrengthSummary> {
        val monthAgo = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
        return workouts.asSequence()
            .filter { it.workout.endedAt != null }
            .flatMap { workout ->
                workout.exercises.asSequence().map { exercise ->
                    Triple(
                        exercise,
                        checkNotNull(workout.workout.endedAt),
                        exercise.sets.filter {
                            it.isCompleted && it.setType == SetType.WORKING && it.reps > 0 && it.weightKg > 0
                        }
                    )
                }
            }
            .filter { it.third.isNotEmpty() }
            .groupBy { it.first.exerciseSlug }
            .map { (slug, sessions) ->
                val ordered = sessions.sortedBy { it.second }
                val perSession = ordered.map { (_, at, sets) ->
                    at to sets.mapNotNull { StrengthMath.estimatedOneRepMax(it.weightKg, it.reps) }.maxOrNull()
                }
                val allSets = ordered.flatMap { it.third }
                val best = allSets.maxWith(compareBy({ it.weightKg }, { it.reps }))
                val bestMax = perSession.mapNotNull { it.second }.maxOrNull()
                val maxThen = perSession.filter { it.first <= monthAgo }.mapNotNull { it.second }.maxOrNull()
                StrengthSummary(
                    slug = slug,
                    name = ordered.last().first.exerciseName,
                    bestEstimatedMaxKg = bestMax,
                    monthChangeKg = if (bestMax != null && maxThen != null) bestMax - maxThen else null,
                    bestWeightKg = best.weightKg,
                    bestReps = best.reps,
                    repMaxes = StrengthMath.distinctRepMaxes(StrengthMath.repMaxes(allSets.map { it.weightKg to it.reps })),
                    history = perSession.mapNotNull { it.second },
                    sessions = ordered.size,
                    lastTrainedAt = ordered.last().second
                )
            }
            .sortedByDescending { it.lastTrainedAt }
    }

    private fun weekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private companion object {
        const val CM_PER_INCH = 2.54
    }
}
