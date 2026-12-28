package com.sixeven.liftlog.domain.food

import com.sixeven.liftlog.data.model.ActivityLevel
import com.sixeven.liftlog.data.model.Sex
import com.sixeven.liftlog.data.model.TrainingGoal
import com.sixeven.liftlog.domain.body.BodyMetrics
import kotlin.math.roundToInt

/** Which way the user's weight should move. */
enum class FoodDirection(val title: String) {
    LOSE("Lose weight"),
    MAINTAIN("Keep your weight"),
    GAIN("Gain weight")
}

/** What we know about the user for working out targets. */
data class NutritionInput(
    val weightKg: Double?,
    val heightCm: Double?,
    val age: Int?,
    val sex: Sex?,
    val activity: ActivityLevel?,
    val trainingGoal: TrainingGoal?,
    val goalWeightKg: Double?,
    val adjustmentKcal: Int = 0
)

data class NutritionTargets(
    val kcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatG: Int,
    val direction: FoodDirection,
    /** Calories that keep the weight steady, before the goal is applied. */
    val maintenanceKcal: Int,
    /** True when the safe minimum raised the target. */
    val floorApplied: Boolean,
    /** True when a weight-loss goal was ignored because the user is already underweight. */
    val lossBlocked: Boolean
)

sealed interface TargetsResult {
    data class Ready(val targets: NutritionTargets) : TargetsResult
    /** Labels of what is still missing, e.g. "height". */
    data class NeedsInfo(val missing: List<String>) : TargetsResult
    /** Calorie targets aren't given to under-18s; they still grow. */
    data object UnderAge : TargetsResult
}

/**
 * Daily calorie and macro targets, following the approach common to food
 * trackers: resting calories (Mifflin-St Jeor) times activity, then a modest
 * deficit or surplus for the goal, with safety limits.
 */
object NutritionCalculator {
    /** Losing more than about 0.75% of body weight a week starts to cost muscle. */
    private const val MAX_LOSS_SHARE_PER_WEEK = 0.0075
    private const val KCAL_PER_KG = 7700.0
    const val MAX_ADJUSTMENT = 500

    fun calculate(input: NutritionInput): TargetsResult {
        val missing = buildList {
            if (input.weightKg == null) add("weight")
            if (input.heightCm == null) add("height")
            if (input.age == null) add("age")
            if (input.activity == null) add("activity level")
        }
        if (missing.isNotEmpty()) return TargetsResult.NeedsInfo(missing)
        val weight = input.weightKg!!
        val height = input.heightCm!!
        val age = input.age!!
        val activity = input.activity!!
        if (age < BodyMetrics.ADULT_AGE) return TargetsResult.UnderAge

        val bmr = 10 * weight + 6.25 * height - 5 * age + sexOffset(input.sex)
        val maintenance = bmr * activity.factor
        val bmi = BodyMetrics.bmi(weight, height) ?: 22.0
        var direction = direction(weight, input.goalWeightKg, input.trainingGoal)
        val lossBlocked = direction == FoodDirection.LOSE && bmi < 18.5
        if (lossBlocked) direction = FoodDirection.MAINTAIN

        val goalShift = when (direction) {
            FoodDirection.LOSE -> -minOf(maintenance * 0.20, weight * MAX_LOSS_SHARE_PER_WEEK * KCAL_PER_KG / 7)
            FoodDirection.GAIN -> minOf(maintenance * 0.10, 400.0)
            FoodDirection.MAINTAIN -> 0.0
        }
        val adjustment = input.adjustmentKcal.coerceIn(-MAX_ADJUSTMENT, MAX_ADJUSTMENT)
        val raw = maintenance + goalShift + adjustment
        val floor = calorieFloor(input.sex)
        val kcal = roundTo(maxOf(raw, floor.toDouble()), 10)

        // Protein by goal, within the 1.6–2.2 g/kg range; for heavier users it is
        // based on the weight at a BMI of 25 so it stays realistic.
        val proteinPerKg = when (direction) {
            FoodDirection.LOSE -> 2.0
            FoodDirection.GAIN -> 1.8
            FoodDirection.MAINTAIN -> 1.6
        }
        val referenceWeight = minOf(weight, 25 * (height / 100) * (height / 100))
        val protein = roundTo(referenceWeight * proteinPerKg, 5)
        var fat = roundTo(kcal * 0.25 / 9, 5)
        var carbs = ((kcal - protein * 4 - fat * 9) / 4.0).roundToInt()
        if (carbs < 50) {
            fat = roundTo(kcal * 0.20 / 9, 5)
            carbs = ((kcal - protein * 4 - fat * 9) / 4.0).roundToInt().coerceAtLeast(0)
        }
        return TargetsResult.Ready(
            NutritionTargets(
                kcal = kcal,
                proteinG = protein,
                carbsG = carbs,
                fatG = fat,
                direction = direction,
                maintenanceKcal = roundTo(maintenance, 10),
                floorApplied = raw < floor,
                lossBlocked = lossBlocked
            )
        )
    }

    /** Goal weight decides first; without one, the training goal does. */
    fun direction(weightKg: Double, goalWeightKg: Double?, goal: TrainingGoal?): FoodDirection {
        if (goalWeightKg != null) {
            val diff = goalWeightKg - weightKg
            return when {
                diff <= -1.0 -> FoodDirection.LOSE
                diff >= 1.0 -> FoodDirection.GAIN
                else -> FoodDirection.MAINTAIN
            }
        }
        return when (goal) {
            TrainingGoal.LOSE_FAT -> FoodDirection.LOSE
            TrainingGoal.BUILD_MUSCLE -> FoodDirection.GAIN
            else -> FoodDirection.MAINTAIN
        }
    }

    /** Lowest daily target we will ever suggest without medical supervision. */
    fun calorieFloor(sex: Sex?): Int = when (sex) {
        Sex.FEMALE -> 1200
        Sex.MALE -> 1500
        else -> 1350
    }

    // Mifflin-St Jeor: +5 for men, −161 for women; the midpoint when not given.
    private fun sexOffset(sex: Sex?): Double = when (sex) {
        Sex.MALE -> 5.0
        Sex.FEMALE -> -161.0
        else -> -78.0
    }

    private fun roundTo(value: Double, step: Int): Int = ((value / step).roundToInt()) * step
}
