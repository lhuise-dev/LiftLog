package com.sixeven.liftlog.domain.food

import com.sixeven.liftlog.domain.body.TrendPoint
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TipKind { START, PROTEIN, CALORIES_LOW, OVER, ON_TRACK }

/** One coaching note, with foods that would fix it. */
data class CoachTip(
    val kind: TipKind,
    val title: String,
    val message: String,
    val suggestions: List<FoodItem> = emptyList()
)

/** The weekly look at the weight trend, with a proposed target change. */
data class CheckIn(
    val weeklyChangeKg: Double,
    val adjustmentDelta: Int,
    val title: String,
    val message: String
)

/**
 * Rule-based food coaching: compares today's food with the targets and
 * suggests specific foods, never an AI chat. The tone stays encouraging.
 */
object FoodCoach {
    private const val PROTEIN_GAP_G = 25
    private const val OVER_MARGIN_KCAL = 150
    private const val ON_TARGET_KCAL = 150

    fun dailyTips(
        targets: NutritionTargets,
        totals: DayTotals,
        entryCount: Int,
        hour: Int,
        catalog: List<FoodItem> = FoodCatalog.foods
    ): List<CoachTip> {
        val left = targets.kcal - totals.kcal
        val proteinLeft = targets.proteinG - totals.proteinG
        val direction = targets.direction
        if (entryCount == 0) {
            return listOf(
                CoachTip(
                    TipKind.START,
                    if (hour < 11) "Start with breakfast" else "Log your first meal",
                    "A breakfast with protein keeps you full longer. Log what you eat and I'll tell you what's missing.",
                    pick(catalog, direction, maxKcal = 350.0, preferProtein = true)
                )
            )
        }
        val tips = mutableListOf<CoachTip>()
        if (-left > OVER_MARGIN_KCAL) {
            tips += CoachTip(
                TipKind.OVER,
                "${(-left).roundToInt()} kcal over today",
                when (direction) {
                    FoodDirection.LOSE -> "No stress, one day won't undo your progress. Keep the rest of today light, or add a 30-minute walk (about 150 kcal)."
                    FoodDirection.GAIN -> "You've passed today's target. That's fine while gaining, just keep the extra to a few hundred calories most days."
                    FoodDirection.MAINTAIN -> "A little over today. Keep tomorrow close to your target and it evens out."
                }
            )
            return tips
        }
        if (proteinLeft > PROTEIN_GAP_G) {
            tips += CoachTip(
                TipKind.PROTEIN,
                "${proteinLeft.roundToInt()} g protein to go",
                "Protein helps your muscles recover from training. Any of these fit in what you have left:",
                pick(catalog, direction, maxKcal = maxOf(left, 120.0), preferProtein = true)
            )
        }
        val evening = hour >= 15
        when {
            direction == FoodDirection.GAIN && left > 400 && evening -> tips += CoachTip(
                TipKind.CALORIES_LOW,
                "${left.roundToInt()} kcal to go",
                "To gain, you need to reach your target most days. Easy ways to add calories without feeling stuffed:",
                pick(catalog, direction, maxKcal = left, preferProtein = false)
            )
            direction == FoodDirection.LOSE && left > 600 && hour >= 18 -> tips += CoachTip(
                TipKind.CALORIES_LOW,
                "${left.roundToInt()} kcal under",
                "Eating far below your target can cost muscle and energy. A filling meal still fits:",
                pick(catalog, direction, maxKcal = left, preferProtein = true)
            )
            direction == FoodDirection.MAINTAIN && left > 500 && hour >= 18 -> tips += CoachTip(
                TipKind.CALORIES_LOW,
                "${left.roundToInt()} kcal left",
                "Add a proper meal or snack to stay at your weight:",
                pick(catalog, direction, maxKcal = left, preferProtein = true)
            )
        }
        if (tips.isEmpty() && abs(left) <= ON_TARGET_KCAL && proteinLeft <= PROTEIN_GAP_G) {
            tips += CoachTip(TipKind.ON_TRACK, "Right on target", "Calories and protein are where they should be today. Nice work.")
        }
        return tips.take(2)
    }

    /**
     * Three foods for the user's direction that fit in [maxKcal]: lean,
     * filling foods for losing; calorie-dense ones for gaining.
     */
    fun pick(catalog: List<FoodItem>, direction: FoodDirection, maxKcal: Double, preferProtein: Boolean): List<FoodItem> {
        val fits = catalog.filter { it.kcal in 40.0..maxKcal }
        val ranked = when {
            direction == FoodDirection.GAIN && !preferProtein ->
                fits.filter { FoodTag.CALORIE_DENSE in it.tags }.sortedByDescending { it.kcal }
            direction == FoodDirection.LOSE ->
                fits.filter { FoodTag.HIGH_PROTEIN in it.tags || FoodTag.FILLING in it.tags }
                    .sortedByDescending { it.proteinDensity }
            direction == FoodDirection.GAIN ->
                fits.filter { FoodTag.HIGH_PROTEIN in it.tags }.sortedByDescending { it.proteinG }
            else -> fits.filter { FoodTag.HIGH_PROTEIN in it.tags }.sortedByDescending { it.proteinDensity }
        }
        return ranked.take(3)
    }

    /**
     * Once a week, compares the weight trend with where it should be heading
     * and proposes a small calorie change. Null if not due or not enough data.
     */
    fun weeklyCheckIn(
        trend: List<TrendPoint>,
        direction: FoodDirection,
        today: LocalDate,
        lastCheckInDay: Long?,
        startDay: LocalDate?
    ): CheckIn? {
        if (lastCheckInDay != null && today.toEpochDay() - lastCheckInDay < 7) return null
        if (startDay != null && ChronoUnit.DAYS.between(startDay, today) < 7) return null
        val latest = trend.lastOrNull { !it.date.isAfter(today) } ?: return null
        if (ChronoUnit.DAYS.between(latest.date, today) > 3) return null
        val earlier = trend.lastOrNull { ChronoUnit.DAYS.between(it.date, latest.date) in 6..14 } ?: return null
        val days = ChronoUnit.DAYS.between(earlier.date, latest.date).toDouble()
        val weekly = (latest.trendKg - earlier.trendKg) * 7 / days
        val share = weekly / latest.trendKg
        val change = formatChange(weekly)
        return when (direction) {
            FoodDirection.LOSE -> when {
                weekly > -0.1 -> CheckIn(weekly, -150, "Weight is holding steady", "Your trend moved $change this week. Lowering your target by 150 kcal gets things moving again.")
                share < -0.01 -> CheckIn(weekly, 150, "Losing a bit fast", "Your trend moved $change this week, more than 1% of your weight. Adding 150 kcal protects your muscle.")
                else -> CheckIn(weekly, 0, "Right on pace", "Your trend moved $change this week. Keep your target as it is.")
            }
            FoodDirection.GAIN -> when {
                weekly < 0.1 -> CheckIn(weekly, 150, "Not gaining yet", "Your trend moved $change this week. Adding 150 kcal a day helps you gain.")
                weekly > 0.5 -> CheckIn(weekly, -100, "Gaining a bit fast", "Your trend moved $change this week. Faster than about 0.5 kg a week is mostly fat, so trim 100 kcal.")
                else -> CheckIn(weekly, 0, "Right on pace", "Your trend moved $change this week, a steady lean gain. Keep your target as it is.")
            }
            FoodDirection.MAINTAIN -> when {
                weekly > 0.3 -> CheckIn(weekly, -100, "Creeping up", "Your trend moved $change this week. Trimming 100 kcal keeps you steady.")
                weekly < -0.3 -> CheckIn(weekly, 100, "Drifting down", "Your trend moved $change this week. Adding 100 kcal keeps you steady.")
                else -> CheckIn(weekly, 0, "Holding steady", "Your trend moved $change this week. Keep your target as it is.")
            }
        }
    }

    private fun formatChange(kg: Double): String {
        val rounded = (kg * 10).roundToInt() / 10.0
        return when {
            rounded > 0 -> "+$rounded kg"
            rounded < 0 -> "−${-rounded} kg"
            else -> "0 kg"
        }
    }
}
