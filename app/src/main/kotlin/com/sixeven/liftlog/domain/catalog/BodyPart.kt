package com.sixeven.liftlog.domain.catalog

import com.sixeven.liftlog.data.model.Exercise

/**
 * The training focus areas shown on the home screen. Each one groups several
 * catalog muscle names, so "Arms" covers biceps, triceps and forearms.
 */
enum class BodyPart(
    val id: String,
    val title: String,
    val tagline: String,
    val muscles: List<String>,
    /** Slugs tried in order for the card artwork. */
    val coverSlugs: List<String>
) {
    CHEST(
        "chest", "Chest", "Press, fly and push for a stronger upper body",
        listOf("Chest"),
        listOf("bench-press", "dumbbell-bench-press", "push-up")
    ),
    BACK(
        "back", "Back", "Rows and pulls for width and posture",
        listOf("Back", "Lats", "Upper Back", "Lower Back"),
        listOf("pull-up", "barbell-row", "lat-pulldown", "machine-row")
    ),
    SHOULDERS(
        "shoulders", "Shoulders", "Overhead strength and round delts",
        listOf("Shoulders", "Rear Delts"),
        listOf("overhead-press", "seated-dumbbell-press", "lateral-raise")
    ),
    ARMS(
        "arms", "Arms", "Curls, extensions and grip work",
        listOf("Biceps", "Triceps", "Forearms"),
        listOf("bicep-curl", "hammer-curl", "dip")
    ),
    LEGS(
        "legs", "Legs", "Squats, lunges and calves",
        listOf("Quads", "Hamstrings", "Calves", "Legs", "Adductors"),
        listOf("squat", "goblet-squat", "front-squat", "smith-machine-squat")
    ),
    GLUTES(
        "glutes", "Glutes", "Hinge and bridge for powerful hips",
        listOf("Glutes", "Hips", "Posterior Chain"),
        listOf("hip-thrust", "dumbbell-hip-thrust", "glute-bridge", "romanian-deadlift")
    ),
    CORE(
        "core", "Core", "Planks, crunches and anti-rotation",
        listOf("Core"),
        listOf("plank", "crunch", "hanging-leg-raise")
    ),
    CARDIO(
        "cardio", "Cardio & Mobility", "Conditioning, stretching and recovery",
        listOf("Mobility"),
        listOf("jumping-jack", "burpee", "mountain-climber")
    );

    /** The sub-muscle filter chips shown on this body part's screen. */
    fun subMuscles(exercises: List<Exercise>): List<String> =
        exercises.filter { it in this }
            .flatMap { it.primaryMuscles }
            .filter { it in muscles }
            .distinct()
            .sortedBy { muscles.indexOf(it) }

    operator fun contains(exercise: Exercise): Boolean {
        if (this == CARDIO && exercise.equipment.equals("Cardio", ignoreCase = true)) return true
        return exercise.primaryMuscles.any { muscle -> muscles.any { it.equals(muscle, ignoreCase = true) } }
    }

    fun coverExercise(exercises: List<Exercise>): Exercise? {
        val inGroup = exercises.filter { it in this && it.framePaths.isNotEmpty() }
        return coverSlugs.firstNotNullOfOrNull { slug -> inGroup.firstOrNull { it.slug == slug } }
            ?: inGroup.firstOrNull()
    }

    companion object {
        fun fromId(id: String?): BodyPart? = entries.firstOrNull { it.id == id }
    }
}
