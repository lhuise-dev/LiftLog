package com.sixeven.liftlog.domain.points

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.DayOfWeek
import java.time.temporal.TemporalAdjusters
import com.sixeven.liftlog.data.model.SetType

object PointsCalculator {
    private const val MIN_COMPLETED_WORKING_SETS = 3
    private const val MIN_WORKOUT_DURATION_MS = 10 * 60 * 1_000L
    private const val DAILY_WORKOUT_LIMIT = 2
    private const val WORKOUT_COMPLETE_POINTS = 50
    private const val POINTS_PER_WORKING_SET = 2
    private const val MAX_SET_POINTS = 60
    private const val POINTS_PER_EXERCISE_PR = 25
    private const val MAX_PR_POINTS = 100
    private const val FIRST_WORKOUT_POINTS = 100
    private const val WEEKLY_GOAL_POINTS = 100
    private const val POINTS_PER_STREAK_WEEK = 20
    private const val MAX_STREAK_POINTS = 200
    private const val MAX_WORKOUT_POINTS = 300

    fun calculate(
        workouts: List<ScoringWorkout>,
        weeklyGoal: Int,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PointsCalculationResult {
        require(weeklyGoal > 0) { "Weekly workout goal must be positive." }
        val sorted = workouts
            .filter { it.endedAt != null }
            .sortedWith(compareBy<ScoringWorkout> { it.endedAt }.thenBy { it.id })
        val prDetection = PrDetector.detect(sorted)
        val dailyAwards = mutableMapOf<LocalDate, Int>()
        val weeklyAwards = mutableMapOf<LocalDate, Int>()
        val awardedWeeks = mutableSetOf<LocalDate>()
        val allAwards = mutableListOf<PointsAward>()
        val pointsByWorkout = mutableMapOf<String, Int>()
        var firstEligibleWorkoutAwarded = false

        sorted.forEach { workout ->
            val endedAt = checkNotNull(workout.endedAt)
            val localDate = Instant.ofEpochMilli(endedAt).atZone(zoneId).toLocalDate()
            val workingSets = workout.exercises.flatMap { exercise ->
                exercise.sets.filter {
                    it.isCompleted && it.type == SetType.WORKING
                }.map { exercise to it }
            }
            val valid = workingSets.size >= MIN_COMPLETED_WORKING_SETS &&
                endedAt - workout.startedAt >= MIN_WORKOUT_DURATION_MS
            if (!valid) {
                pointsByWorkout[workout.id] = 0
                return@forEach
            }

            val awardsToday = dailyAwards[localDate] ?: 0
            if (awardsToday >= DAILY_WORKOUT_LIMIT) {
                pointsByWorkout[workout.id] = 0
                return@forEach
            }
            dailyAwards[localDate] = awardsToday + 1

            val weekStart = localDate.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
            )
            weeklyAwards[weekStart] = (weeklyAwards[weekStart] ?: 0) + 1

            val baseAwards = mutableListOf<UnidentifiedAward>()
            baseAwards += UnidentifiedAward(
                WORKOUT_COMPLETE_POINTS,
                PointsReason.WORKOUT_COMPLETE,
                "Valid workout complete"
            )

            workingSets.take(MAX_SET_POINTS / POINTS_PER_WORKING_SET).forEach { (exercise, set) ->
                baseAwards += UnidentifiedAward(
                    POINTS_PER_WORKING_SET,
                    PointsReason.WORKING_SET,
                    "Working set ${set.setNumber} · ${exercise.name}"
                )
            }

            val exercisePrs = prDetection.achievementsByWorkout[workout.id]
                .orEmpty()
                .groupBy { it.exerciseSlug }
                .values
                .sortedBy { it.first().exerciseName }
                .take(MAX_PR_POINTS / POINTS_PER_EXERCISE_PR)
            exercisePrs.forEach { records ->
                val labels = records.map { it.type.label }.distinct().sorted()
                baseAwards += UnidentifiedAward(
                    POINTS_PER_EXERCISE_PR,
                    PointsReason.PERSONAL_RECORD,
                    "New ${labels.joinToString()} PR · ${records.first().exerciseName}"
                )
            }

            if (!firstEligibleWorkoutAwarded) {
                baseAwards += UnidentifiedAward(
                    FIRST_WORKOUT_POINTS,
                    PointsReason.FIRST_WORKOUT,
                    "First valid workout"
                )
                firstEligibleWorkoutAwarded = true
            }

            val cappedBaseAwards = capWorkoutAwards(baseAwards)
            val workoutAwards = cappedBaseAwards.mapIndexed { index, award ->
                PointsAward(
                    id = "${workout.id}:base:$index",
                    workoutId = workout.id,
                    amount = award.amount,
                    reason = award.reason,
                    description = award.description,
                    createdAt = endedAt
                )
            }.toMutableList()

            if (
                weeklyAwards[weekStart] == weeklyGoal &&
                awardedWeeks.add(weekStart)
            ) {
                val streak = consecutiveGoalWeeks(weekStart, weeklyAwards, weeklyGoal)
                workoutAwards += PointsAward(
                    id = "${workout.id}:weekly",
                    workoutId = workout.id,
                    amount = WEEKLY_GOAL_POINTS,
                    reason = PointsReason.WEEKLY_GOAL,
                    description = "Weekly goal reached",
                    createdAt = endedAt
                )
                val streakPoints = (streak * POINTS_PER_STREAK_WEEK)
                    .coerceAtMost(MAX_STREAK_POINTS)
                if (streakPoints > 0) {
                    workoutAwards += PointsAward(
                        id = "${workout.id}:streak",
                        workoutId = workout.id,
                        amount = streakPoints,
                        reason = PointsReason.WEEKLY_STREAK,
                        description = "$streak-week training streak",
                        createdAt = endedAt
                    )
                }
            }

            allAwards += workoutAwards
            pointsByWorkout[workout.id] = workoutAwards.sumOf { it.amount }
        }

        return PointsCalculationResult(allAwards, pointsByWorkout, prDetection)
    }

    private fun capWorkoutAwards(awards: List<UnidentifiedAward>): List<UnidentifiedAward> {
        val capped = awards.toMutableList()
        var excess = (capped.sumOf { it.amount } - MAX_WORKOUT_POINTS).coerceAtLeast(0)
        for (index in capped.indices.reversed()) {
            if (excess == 0) break
            val reduction = minOf(excess, capped[index].amount)
            capped[index] = capped[index].copy(amount = capped[index].amount - reduction)
            excess -= reduction
        }
        return capped.filter { it.amount > 0 }
    }

    private fun consecutiveGoalWeeks(
        currentWeek: LocalDate,
        counts: Map<LocalDate, Int>,
        goal: Int
    ): Int {
        var current = currentWeek
        var streak = 0
        while ((counts[current] ?: 0) >= goal) {
            streak += 1
            current = current.minusWeeks(1)
        }
        return streak
    }

    private data class UnidentifiedAward(
        val amount: Int,
        val reason: PointsReason,
        val description: String
    )

    private val PersonalRecordType.label: String
        get() = when (this) {
            PersonalRecordType.MAX_WEIGHT -> "max weight"
            PersonalRecordType.EST_1RM -> "estimated 1RM"
            PersonalRecordType.MAX_REPS -> "max reps"
            PersonalRecordType.VOLUME -> "volume"
        }
}
