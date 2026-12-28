package com.sixeven.liftlog.domain.catalog

import com.sixeven.liftlog.data.model.Exercise
import com.sixeven.liftlog.data.model.ExperienceLevel
import com.sixeven.liftlog.data.model.TrainingGoal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyPartTest {
    private fun exercise(
        slug: String,
        muscles: List<String>,
        equipment: String = "Dumbbell",
        category: String? = "weight_reps",
        frames: List<String> = listOf("exercises/$slug/1.svg")
    ) = Exercise(
        slug = slug,
        name = slug,
        primaryMuscles = muscles,
        secondaryMuscles = emptyList(),
        equipment = equipment,
        category = category,
        instructions = emptyList(),
        framePaths = frames,
        isCustom = false,
        customMuscle = null,
        customEquipment = null,
        updatedAt = null
    )

    @Test
    fun armsGroupsBicepsTricepsAndForearms() {
        assertTrue(exercise("curl", listOf("Biceps")) in BodyPart.ARMS)
        assertTrue(exercise("pushdown", listOf("Triceps")) in BodyPart.ARMS)
        assertTrue(exercise("wrist-curl", listOf("Forearms")) in BodyPart.ARMS)
        assertFalse(exercise("squat", listOf("Quads")) in BodyPart.ARMS)
    }

    @Test
    fun cardioIncludesCardioEquipmentAndMobility() {
        assertTrue(exercise("bike", listOf("Legs"), equipment = "Cardio") in BodyPart.CARDIO)
        assertTrue(exercise("stretch", listOf("Mobility"), equipment = "Bodyweight") in BodyPart.CARDIO)
        assertFalse(exercise("curl", listOf("Biceps")) in BodyPart.CARDIO)
    }

    @Test
    fun subMusclesFollowGroupOrder() {
        val exercises = listOf(
            exercise("a", listOf("Forearms")),
            exercise("b", listOf("Biceps")),
            exercise("c", listOf("Triceps")),
            exercise("d", listOf("Chest"))
        )
        assertEquals(listOf("Biceps", "Triceps", "Forearms"), BodyPart.ARMS.subMuscles(exercises))
    }

    @Test
    fun coverPrefersConfiguredSlugThenAnyIllustratedExercise() {
        val exercises = listOf(
            exercise("cable-fly", listOf("Chest")),
            exercise("bench-press", listOf("Chest"))
        )
        assertEquals("bench-press", BodyPart.CHEST.coverExercise(exercises)?.slug)
        val fallback = listOf(exercise("no-art", listOf("Core"), frames = emptyList()), exercise("dead-bug", listOf("Core")))
        assertEquals("dead-bug", BodyPart.CORE.coverExercise(fallback)?.slug)
    }

    @Test
    fun repSchemesMatchExerciseType() {
        val weighted = RepSchemes.forExercise(exercise("row", listOf("Back")))
        assertEquals(
            listOf("4 × 8–12 reps", "5 × 5 reps", "3 × 12–15 reps", "3 × 15–20 reps"),
            weighted.map { it.headline }
        )
        assertEquals(TrainingGoal.entries, weighted.map { it.goal })
        assertEquals(10, weighted[0].targetReps)

        val hold = RepSchemes.forExercise(exercise("plank", listOf("Core"), category = "duration"))
        assertTrue(hold.all { it.unit == RepUnit.SECONDS })
        assertEquals("3 × 40s", hold[0].compactLabel)

        val custom = RepSchemes.forExercise(exercise("custom", listOf("Chest"), category = null))
        assertEquals(weighted, custom)
    }

    @Test
    fun planFollowsGoalAndExperience() {
        val row = exercise("row", listOf("Back"))
        assertEquals(TrainingGoal.BUILD_MUSCLE, RepSchemes.forGoal(row, null, null).goal)

        val lean = RepSchemes.forGoal(row, TrainingGoal.LOSE_FAT, ExperienceLevel.SOME)
        assertEquals(3, lean.sets)
        assertEquals(45, lean.restSeconds)

        // New lifters do one set fewer (never below 3, the points minimum), experienced one more (capped at 5).
        assertEquals(3, RepSchemes.forGoal(row, TrainingGoal.BUILD_MUSCLE, ExperienceLevel.NEW).sets)
        assertEquals(3, RepSchemes.forGoal(row, TrainingGoal.LOSE_FAT, ExperienceLevel.NEW).sets)
        assertEquals(4, RepSchemes.forGoal(row, TrainingGoal.GET_STRONGER, ExperienceLevel.NEW).sets)
        assertEquals(5, RepSchemes.forGoal(row, TrainingGoal.BUILD_MUSCLE, ExperienceLevel.EXPERIENCED).sets)
        assertEquals(5, RepSchemes.forGoal(row, TrainingGoal.GET_STRONGER, ExperienceLevel.EXPERIENCED).sets)

        // Interval and continuous cardio keep their structure.
        val bike = exercise("bike", listOf("Cardio"), category = "distance_duration")
        assertEquals(6, RepSchemes.forGoal(bike, TrainingGoal.LOSE_FAT, ExperienceLevel.NEW).sets)
        assertEquals("20–25 min", RepSchemes.forGoal(bike, TrainingGoal.STAY_FIT, ExperienceLevel.EXPERIENCED).compactLabel)
    }
}
