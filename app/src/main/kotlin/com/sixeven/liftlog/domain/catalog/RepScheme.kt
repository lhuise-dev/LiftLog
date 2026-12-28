package com.sixeven.liftlog.domain.catalog

import com.sixeven.liftlog.data.model.Exercise
import com.sixeven.liftlog.data.model.ExperienceLevel
import com.sixeven.liftlog.data.model.TrainingGoal

enum class RepUnit(val short: String, val compact: String) {
    REPS("reps", ""),
    SECONDS("sec", "s"),
    MINUTES("min", " min")
}

/**
 * A general, goal-based set and rep recommendation. These are standard
 * training ranges, not exercise-specific coaching instructions.
 */
data class RepScheme(
    val goal: TrainingGoal,
    val sets: Int,
    val repsLow: Int,
    val repsHigh: Int,
    val unit: RepUnit,
    val restSeconds: Int
) {
    val id: String get() = goal.name

    /** Short option label, e.g. "Muscle". */
    val label: String get() = goal.short

    val targetReps: Int get() = (repsLow + repsHigh) / 2

    val repsLabel: String
        get() = if (repsLow == repsHigh) "$repsLow" else "$repsLow–$repsHigh"

    val headline: String
        get() = if (sets == 1) "$repsLabel ${unit.short}" else "$sets × $repsLabel ${unit.short}"

    /** Fits a narrow option tile: "4 × 8–12", "3 × 40s", "20–25 min". */
    val compactLabel: String
        get() = if (sets == 1) "$repsLabel${unit.compact}" else "$sets × $repsLabel${unit.compact}"
}

object RepSchemes {
    private const val MIN_PLAN_SETS = 3

    /** One plan per training goal, in [TrainingGoal] order, adjusted for experience. */
    fun forExercise(exercise: Exercise, experience: ExperienceLevel? = null): List<RepScheme> =
        base(exercise.category).map { it.adjustedFor(experience ?: ExperienceLevel.DEFAULT) }

    /** The plan that matches the user's goal; falls back to the default goal. */
    fun forGoal(exercise: Exercise, goal: TrainingGoal?, experience: ExperienceLevel?): RepScheme {
        val target = goal ?: TrainingGoal.DEFAULT
        return forExercise(exercise, experience).first { it.goal == target }
    }

    private fun base(category: String?): List<RepScheme> = when (category) {
        "duration" -> listOf(
            RepScheme(TrainingGoal.BUILD_MUSCLE, 3, 40, 40, RepUnit.SECONDS, 45),
            RepScheme(TrainingGoal.GET_STRONGER, 4, 45, 45, RepUnit.SECONDS, 60),
            RepScheme(TrainingGoal.LOSE_FAT, 3, 30, 30, RepUnit.SECONDS, 30),
            RepScheme(TrainingGoal.STAY_FIT, 3, 60, 60, RepUnit.SECONDS, 45)
        )
        "distance_duration" -> listOf(
            RepScheme(TrainingGoal.BUILD_MUSCLE, 1, 10, 10, RepUnit.MINUTES, 0),
            RepScheme(TrainingGoal.GET_STRONGER, 1, 10, 10, RepUnit.MINUTES, 0),
            RepScheme(TrainingGoal.LOSE_FAT, 6, 1, 1, RepUnit.MINUTES, 60),
            RepScheme(TrainingGoal.STAY_FIT, 1, 20, 25, RepUnit.MINUTES, 0)
        )
        "bodyweight_reps", "assisted_bodyweight" -> listOf(
            RepScheme(TrainingGoal.BUILD_MUSCLE, 4, 10, 15, RepUnit.REPS, 60),
            RepScheme(TrainingGoal.GET_STRONGER, 4, 5, 8, RepUnit.REPS, 120),
            RepScheme(TrainingGoal.LOSE_FAT, 3, 12, 15, RepUnit.REPS, 45),
            RepScheme(TrainingGoal.STAY_FIT, 3, 15, 20, RepUnit.REPS, 30)
        )
        else -> listOf(
            RepScheme(TrainingGoal.BUILD_MUSCLE, 4, 8, 12, RepUnit.REPS, 90),
            RepScheme(TrainingGoal.GET_STRONGER, 5, 5, 5, RepUnit.REPS, 150),
            RepScheme(TrainingGoal.LOSE_FAT, 3, 12, 15, RepUnit.REPS, 45),
            RepScheme(TrainingGoal.STAY_FIT, 3, 15, 20, RepUnit.REPS, 45)
        )
    }

    /**
     * New lifters do one set fewer, experienced lifters one more. Plans never
     * drop below 3 sets, so one exercise done as suggested still meets the
     * 3-working-set points rule. Cardio blocks keep their structure.
     */
    private fun RepScheme.adjustedFor(experience: ExperienceLevel): RepScheme {
        if (unit == RepUnit.MINUTES || sets < 3) return this
        return when (experience) {
            ExperienceLevel.NEW -> copy(sets = (sets - 1).coerceAtLeast(MIN_PLAN_SETS))
            ExperienceLevel.SOME -> this
            ExperienceLevel.EXPERIENCED -> copy(sets = (sets + 1).coerceAtMost(5))
        }
    }
}
