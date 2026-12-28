package com.sixeven.liftlog.ui.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.PersonalRecord
import com.sixeven.liftlog.data.model.PointsLedgerEntry
import com.sixeven.liftlog.data.model.WeightUnit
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
    val isLoading: Boolean = true
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    progressRepository: ProgressRepository,
    workoutRepository: WorkoutRepository,
    profileRepository: ProfileRepository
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
                combine(workoutRepository.history, profileRepository.profile) { workouts, profile ->
                    Triple(
                        workouts,
                        profile?.weeklyGoal ?: 3,
                        profile?.unit ?: WeightUnit.KG
                    )
                }
            ) { progress, history ->
                buildState(
                    rank = progress.first,
                    ledger = progress.second,
                    records = progress.third,
                    workouts = history.first,
                    weeklyGoal = history.second,
                    unit = history.third
                )
            }.collect { state -> _uiState.update { state } }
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

    private fun weekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}
