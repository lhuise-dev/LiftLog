package com.sixeven.liftlog.domain.points

import com.sixeven.liftlog.data.model.SetType
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PointsCalculatorTest {
    private val utc = ZoneId.of("UTC")
    private val monday = Instant.parse("2026-01-05T09:00:00Z").toEpochMilli()

    @Test
    fun invalidWorkoutEarnsNoPoints() {
        val invalid = workout("short", monday, setCount = 3, durationMinutes = 9)

        val result = PointsCalculator.calculate(listOf(invalid), weeklyGoal = 3, zoneId = utc)

        assertEquals(0, result.workoutPoints["short"])
        assertTrue(result.awards.isEmpty())
    }

    @Test
    fun bodyweightWorkoutWithZeroKgSetsEarnsPoints() {
        val bodyweight = workout(
            "pushups",
            monday,
            durationMinutes = 12,
            exercises = exerciseSet(1, 3, 0.0, 9)
        )

        val result = PointsCalculator.calculate(listOf(bodyweight), weeklyGoal = 3, zoneId = utc)

        // 50 completion + 3 sets x 2 + 100 first workout, plus any PR bonus.
        assertTrue((result.workoutPoints["pushups"] ?: 0) >= 156)
    }

    @Test
    fun workoutWithTwoWorkingSetsEarnsNothing() {
        val result = PointsCalculator.calculate(
            listOf(workout("two-sets", monday, setCount = 2, durationMinutes = 30)),
            weeklyGoal = 3,
            zoneId = utc
        )

        assertEquals(0, result.workoutPoints["two-sets"])
    }

    @Test
    fun thirdPointsEligibleWorkoutInOneDayEarnsNothing() {
        val workouts = listOf(
            workout("one", monday),
            workout("two", monday + 2 * HOUR),
            workout("three", monday + 4 * HOUR)
        )

        val result = PointsCalculator.calculate(workouts, weeklyGoal = 5, zoneId = utc)

        assertTrue((result.workoutPoints["one"] ?: 0) > 0)
        assertTrue((result.workoutPoints["two"] ?: 0) > 0)
        assertEquals(0, result.workoutPoints["three"])
    }

    @Test
    fun baseWorkoutPointsAreCappedAtThreeHundred() {
        val baseline = workout(
            "baseline",
            monday,
            exercises = exerciseSet(4, 8, 50.0, 8),
            durationMinutes = 5
        )
        val firstValid = workout(
            "first-valid",
            monday + DAY,
            exercises = exerciseSet(4, 8, 60.0, 8),
            setCount = 32
        )

        val result = PointsCalculator.calculate(
            listOf(baseline, firstValid),
            weeklyGoal = 10,
            zoneId = utc
        )

        assertEquals(300, result.workoutPoints["first-valid"])
        assertTrue(result.awards.filter { it.workoutId == "first-valid" }
            .filter { it.reason != PointsReason.WEEKLY_GOAL && it.reason != PointsReason.WEEKLY_STREAK }
            .sumOf { it.amount } <= 300)
    }

    @Test
    fun awardsWeeklyGoalAndConsecutiveWeekStreak() {
        val weekOne = workout("week-one", monday)
        val weekTwo = workout("week-two", monday + 7 * DAY)

        val result = PointsCalculator.calculate(
            listOf(weekOne, weekTwo),
            weeklyGoal = 1,
            zoneId = utc
        )

        val streakAwards = result.awards.filter { it.reason == PointsReason.WEEKLY_STREAK }
        assertEquals(listOf(20, 40), streakAwards.map { it.amount })
        assertEquals(2, result.awards.count { it.reason == PointsReason.WEEKLY_GOAL })
    }

    @Test
    fun recalculationWithoutDeletedWorkoutRemovesItsAwards() {
        val first = workout("first", monday)
        val second = workout("second", monday + DAY)
        val beforeDelete = PointsCalculator.calculate(listOf(first, second), 10, utc)
        val afterDelete = PointsCalculator.calculate(listOf(first), 10, utc)

        assertTrue(beforeDelete.awards.any { it.workoutId == "second" })
        assertFalse(afterDelete.awards.any { it.workoutId == "second" })
        assertTrue(afterDelete.awards.sumOf { it.amount } < beforeDelete.awards.sumOf { it.amount })
    }

    private fun workout(
        id: String,
        startedAt: Long,
        setCount: Int = 3,
        durationMinutes: Long = 10,
        exercises: List<ScoringExercise> = exerciseSet(1, setCount, 50.0, 8)
    ) = ScoringWorkout(
        id = id,
        startedAt = startedAt,
        endedAt = startedAt + durationMinutes * MINUTE,
        exercises = exercises
    )

    private fun exerciseSet(
        exerciseCount: Int,
        setsPerExercise: Int,
        weightKg: Double,
        reps: Int
    ) = (1..exerciseCount).map { index ->
        ScoringExercise(
            slug = "exercise-$index",
            name = "Exercise $index",
            sets = (1..setsPerExercise).map { setNumber ->
                ScoringSet(
                    setNumber = setNumber,
                    weightKg = weightKg,
                    reps = reps,
                    type = SetType.WORKING,
                    isCompleted = true
                )
            }
        )
    }

    private companion object {
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val DAY = 24 * HOUR
    }
}
