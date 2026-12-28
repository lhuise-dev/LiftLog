package com.sixeven.liftlog.domain.food

import java.time.LocalTime

enum class Meal(val title: String) {
    BREAKFAST("Breakfast"),
    LUNCH("Lunch"),
    DINNER("Dinner"),
    SNACKS("Snacks");

    companion object {
        fun fromName(name: String?): Meal = entries.firstOrNull { it.name == name } ?: SNACKS

        /** The meal people usually log at this time of day. */
        fun forTime(time: LocalTime = LocalTime.now()): Meal = when (time.hour) {
            in 4..10 -> BREAKFAST
            in 11..14 -> LUNCH
            in 17..21 -> DINNER
            else -> SNACKS
        }
    }
}

/** What the coach uses to pick suggestions. */
enum class FoodTag {
    /** Lots of protein for the calories. */
    HIGH_PROTEIN,
    /** Many calories in a small portion: easy for gaining. */
    CALORIE_DENSE,
    /** Few calories for a big, filling portion: good for losing. */
    FILLING
}

enum class FoodSource { BUILT_IN, OPEN_FOOD_FACTS, QUICK_ADD }

/** A food with its nutrition for one serving. */
data class FoodItem(
    /** Stable id: "builtin:rice", "off:<barcode>" or "quick:<uuid>". */
    val key: String,
    val name: String,
    val servingLabel: String,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val brand: String? = null,
    val source: FoodSource = FoodSource.BUILT_IN,
    val tags: Set<FoodTag> = emptySet()
) {
    /** Grams of protein per 100 kcal: higher means leaner. */
    val proteinDensity: Double get() = if (kcal <= 0) 0.0 else proteinG / kcal * 100
}

/** One logged food: a snapshot, so later edits to a food never change history. */
data class FoodEntry(
    val id: String,
    val epochDay: Long,
    val meal: Meal,
    val food: FoodItem,
    val servings: Double,
    val loggedAt: Long
) {
    val kcal: Double get() = food.kcal * servings
    val proteinG: Double get() = food.proteinG * servings
    val carbsG: Double get() = food.carbsG * servings
    val fatG: Double get() = food.fatG * servings
}

data class DayTotals(val kcal: Double = 0.0, val proteinG: Double = 0.0, val carbsG: Double = 0.0, val fatG: Double = 0.0) {
    companion object {
        fun of(entries: List<FoodEntry>) = DayTotals(
            kcal = entries.sumOf { it.kcal },
            proteinG = entries.sumOf { it.proteinG },
            carbsG = entries.sumOf { it.carbsG },
            fatG = entries.sumOf { it.fatG }
        )
    }
}

object FoodLimits {
    /** Most servings of one food in a single entry. */
    const val MAX_SERVINGS = 20.0
}
