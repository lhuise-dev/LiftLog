package com.sixeven.liftlog.domain.points

import com.sixeven.liftlog.data.model.SetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrDetectorTest {
    @Test
    fun firstLoggedExerciseCreatesBaselinesButNoPrAchievements() {
        val result = PrDetector.detect(listOf(workout("baseline", 50.0, 8)))

        assertTrue(result.achievementsByWorkout.isEmpty())
        assertEquals(4, result.currentRecords.size)
    }

    @Test
    fun heavierWeightAndMoreRepsAtSameOrHigherWeightAreDetected() {
        val baseline = workout("baseline", 50.0, 8)
        val newBest = workout("new-best", 60.0, 10, startedAt = 1_000_000)

        val result = PrDetector.detect(listOf(baseline, newBest))

        val types = result.achievementsByWorkout["new-best"].orEmpty().map { it.type }.toSet()
        assertTrue(PersonalRecordType.MAX_WEIGHT in types)
        assertTrue(PersonalRecordType.EST_1RM in types)
        assertTrue(PersonalRecordType.MAX_REPS in types)
        assertTrue(PersonalRecordType.VOLUME in types)
        assertFalse(result.achievementsByWorkout["baseline"].orEmpty().isNotEmpty())
    }

    @Test
    fun oneRepMaxIgnoresSetsAboveTwelveReps() {
        val result = PrDetector.detect(
            listOf(workout("baseline", 50.0, 20))
        )

        assertFalse(result.currentRecords.any { it.type == PersonalRecordType.EST_1RM })
    }

    @Test
    fun maxRepsRequiresBeatingEveryEarlierSetAtSameOrHigherWeight() {
        val baseline = workout("baseline", 80.0, 10)
        val noMaxReps = workout("attempt", 70.0, 9, startedAt = 1_000_000)

        val result = PrDetector.detect(listOf(baseline, noMaxReps))

        assertFalse(
            result.achievementsByWorkout["attempt"].orEmpty()
                .any { it.type == PersonalRecordType.MAX_REPS }
        )
    }

    private fun workout(
        id: String,
        weightKg: Double,
        reps: Int,
        startedAt: Long = 0
    ) = ScoringWorkout(
        id = id,
        startedAt = startedAt,
        endedAt = startedAt + 1_000,
        exercises = listOf(
            ScoringExercise(
                slug = "bench-press",
                name = "Bench Press",
                sets = listOf(
                    ScoringSet(1, weightKg, reps, SetType.WORKING, true),
                    ScoringSet(2, weightKg, reps, SetType.WORKING, true)
                )
            )
        )
    )
}
