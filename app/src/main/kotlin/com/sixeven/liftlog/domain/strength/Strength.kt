package com.sixeven.liftlog.domain.strength

import com.sixeven.liftlog.data.model.PreviousSet
import com.sixeven.liftlog.data.model.SetType
import com.sixeven.liftlog.data.model.WeightUnit
import kotlin.math.roundToInt

const val KG_TO_LB = 2.2046226218

object StrengthMath {
    /** Epley's formula; unreliable past 12 reps, so those sets are skipped. */
    const val MAX_ESTIMATE_REPS = 12

    /** Rep counts shown in the "best sets" row. */
    val REP_MAX_COUNTS = listOf(1, 3, 5, 8, 10, 12)

    fun estimatedOneRepMax(weightKg: Double, reps: Int): Double? = when {
        weightKg <= 0 || reps !in 1..MAX_ESTIMATE_REPS -> null
        reps == 1 -> weightKg
        else -> weightKg * (1.0 + reps / 30.0)
    }

    /**
     * Heaviest weight lifted for at least N reps, for each N in [counts]. A set
     * of 60 kg × 8 also counts as a 5-rep best of 60 kg.
     */
    fun repMaxes(sets: List<Pair<Double, Int>>, counts: List<Int> = REP_MAX_COUNTS): Map<Int, Double> =
        counts.mapNotNull { target ->
            sets.filter { it.second >= target && it.first > 0 }
                .maxOfOrNull { it.first }
                ?.let { target to it }
        }.toMap()

    /**
     * Drops rep counts that repeat a weight, keeping the most reps for each
     * weight: {1: 70, 3: 70, 5: 60, 8: 60} becomes {3: 70, 8: 60}.
     */
    fun distinctRepMaxes(repMaxes: Map<Int, Double>): Map<Int, Double> =
        repMaxes.entries
            .groupBy { it.value }
            .map { (weight, entries) -> entries.maxOf { it.key } to weight }
            .sortedBy { it.first }
            .toMap()
}

enum class SuggestionKind { ADD_WEIGHT, REPEAT, ADD_REPS }

/**
 * What to try next, in the user's display unit. [weight] is null for
 * bodyweight moves, where the suggestion is only a rep count.
 */
data class NextSetSuggestion(
    val kind: SuggestionKind,
    val weight: Double?,
    val reps: Int,
    val reason: String
)

/**
 * Double progression, as most lifting apps use: once every working set reaches
 * the rep target, add a small amount of weight; until then, keep the weight and
 * build reps.
 */
object ProgressionAdvisor {
    fun suggest(
        lastSession: List<PreviousSet>,
        targetReps: Int,
        category: String?,
        lowerBody: Boolean,
        unit: WeightUnit
    ): NextSetSuggestion? {
        if (category == "duration" || category == "distance_duration") return null
        val working = lastSession.filter { it.isCompleted && it.setType == SetType.WORKING && it.reps > 0 }
        if (working.isEmpty() || targetReps <= 0) return null

        val bodyweight = category == "bodyweight_reps" || category == "assisted_bodyweight" ||
            working.all { it.weightKg <= 0.0 }
        if (bodyweight) {
            val lowest = working.minOf { it.reps }
            return NextSetSuggestion(
                kind = SuggestionKind.ADD_REPS,
                weight = null,
                reps = lowest + 1,
                reason = "Last time your hardest set was $lowest reps. Beat it by one."
            )
        }

        val top = working.maxOf { it.weightKg }
        val topSets = working.filter { it.weightKg == top }
        val topDisplay = toDisplay(top, unit)
        val label = formatWeight(topDisplay, unit)
        return if (topSets.all { it.reps >= targetReps }) {
            val step = increment(lowerBody, unit)
            val next = roundForUnit(topDisplay + step, unit)
            NextSetSuggestion(
                kind = SuggestionKind.ADD_WEIGHT,
                weight = next,
                reps = targetReps,
                reason = "You hit $targetReps reps on every set at $label. Time to add weight."
            )
        } else {
            NextSetSuggestion(
                kind = SuggestionKind.REPEAT,
                weight = roundForUnit(topDisplay, unit),
                reps = targetReps,
                reason = "Stay at $label until every set reaches $targetReps reps."
            )
        }
    }

    /** Lower-body lifts move more weight, so they progress in bigger steps. */
    fun increment(lowerBody: Boolean, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> if (lowerBody) 5.0 else 2.5
        WeightUnit.LB -> if (lowerBody) 10.0 else 5.0
    }

    fun toDisplay(weightKg: Double, unit: WeightUnit): Double =
        if (unit == WeightUnit.LB) weightKg * KG_TO_LB else weightKg

    /** Snaps to plate-friendly steps: 0.25 kg or 0.5 lb, so no float noise shows. */
    fun roundForUnit(value: Double, unit: WeightUnit): Double = when (unit) {
        WeightUnit.KG -> (value * 4).roundToInt() / 4.0
        WeightUnit.LB -> (value * 2).roundToInt() / 2.0
    }

    fun formatWeight(value: Double, unit: WeightUnit): String {
        val rounded = roundForUnit(value, unit)
        val text = if (rounded == rounded.toLong().toDouble()) rounded.toLong().toString() else rounded.toString()
        return "$text ${unit.name.lowercase()}"
    }
}
