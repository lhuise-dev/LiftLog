package com.sixeven.liftlog.domain.food

import com.sixeven.liftlog.data.model.ActivityLevel
import com.sixeven.liftlog.data.model.Sex
import com.sixeven.liftlog.data.model.TrainingGoal
import com.sixeven.liftlog.data.remote.OpenFoodFactsParser
import com.sixeven.liftlog.domain.body.TrendPoint
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodTest {
    private fun input(
        weight: Double? = 70.0,
        height: Double? = 170.0,
        age: Int? = 28,
        sex: Sex? = Sex.MALE,
        activity: ActivityLevel? = ActivityLevel.ACTIVE,
        goal: TrainingGoal? = TrainingGoal.BUILD_MUSCLE,
        goalWeight: Double? = null,
        adjustment: Int = 0
    ) = NutritionInput(weight, height, age, sex, activity, goal, goalWeight, adjustment)

    private fun ready(input: NutritionInput) = (NutritionCalculator.calculate(input) as TargetsResult.Ready).targets

    @Test
    fun losingUsesModestDeficitAndHighProtein() {
        val t = ready(input(goalWeight = 65.0))
        assertEquals(FoodDirection.LOSE, t.direction)
        assertEquals(2520, t.maintenanceKcal)
        assertEquals(2020, t.kcal)
        assertEquals(140, t.proteinG)
        assertEquals(55, t.fatG)
        assertEquals(241, t.carbsG)
    }

    @Test
    fun gainingAddsTenPercent() {
        val t = ready(input(goalWeight = 75.0))
        assertEquals(FoodDirection.GAIN, t.direction)
        assertEquals(2770, t.kcal)
        assertEquals(125, t.proteinG)
    }

    @Test
    fun trainingGoalDecidesWithoutGoalWeight() {
        assertEquals(FoodDirection.GAIN, ready(input(goal = TrainingGoal.BUILD_MUSCLE)).direction)
        assertEquals(FoodDirection.LOSE, ready(input(goal = TrainingGoal.LOSE_FAT)).direction)
        assertEquals(FoodDirection.MAINTAIN, ready(input(goal = TrainingGoal.STAY_FIT)).direction)
    }

    @Test
    fun safetyLimits() {
        val small = ready(input(weight = 45.0, height = 150.0, age = 60, sex = Sex.FEMALE, activity = ActivityLevel.SEDENTARY, goalWeight = 40.0))
        assertEquals(1200, small.kcal)
        assertTrue(small.floorApplied)
        val underweight = ready(input(weight = 45.0, height = 170.0, goalWeight = 42.0))
        assertEquals(FoodDirection.MAINTAIN, underweight.direction)
        assertTrue(underweight.lossBlocked)
        assertEquals(TargetsResult.UnderAge, NutritionCalculator.calculate(input(age = 16)))
        val missing = NutritionCalculator.calculate(input(height = null, activity = null)) as TargetsResult.NeedsInfo
        assertEquals(listOf("height", "activity level"), missing.missing)
        assertEquals(ready(input()).kcal + 500, ready(input(adjustment = 900)).kcal)
    }

    @Test
    fun coachSuggestsFoodsForTheGoal() {
        val gain = ready(input(goalWeight = 75.0))
        val start = FoodCoach.dailyTips(gain, DayTotals(), entryCount = 0, hour = 8)
        assertEquals(TipKind.START, start.single().kind)

        val evening = FoodCoach.dailyTips(gain, DayTotals(kcal = 1800.0, proteinG = 110.0), entryCount = 3, hour = 19)
        val low = evening.first { it.kind == TipKind.CALORIES_LOW }
        assertTrue(low.suggestions.isNotEmpty())
        assertTrue(low.suggestions.all { FoodTag.CALORIE_DENSE in it.tags })

        val lose = ready(input(goalWeight = 65.0))
        val protein = FoodCoach.dailyTips(lose, DayTotals(kcal = 1200.0, proteinG = 60.0), entryCount = 2, hour = 13)
        val proteinTip = protein.first { it.kind == TipKind.PROTEIN }
        assertTrue(proteinTip.suggestions.first().proteinDensity >= 15)

        val over = FoodCoach.dailyTips(lose, DayTotals(kcal = 2400.0, proteinG = 150.0), entryCount = 5, hour = 21)
        assertEquals(listOf(TipKind.OVER), over.map { it.kind })

        val onTrack = FoodCoach.dailyTips(lose, DayTotals(kcal = 2000.0, proteinG = 135.0), entryCount = 4, hour = 21)
        assertEquals(listOf(TipKind.ON_TRACK), onTrack.map { it.kind })
    }

    @Test
    fun weeklyCheckInAdjustsFromTrend() {
        val today = LocalDate.of(2026, 3, 15)
        val flat = listOf(TrendPoint(today.minusDays(7), 70.0, 70.0), TrendPoint(today, 70.0, 70.0))
        val stalled = FoodCoach.weeklyCheckIn(flat, FoodDirection.LOSE, today, lastCheckInDay = null, startDay = today.minusDays(10))
        assertEquals(-150, stalled!!.adjustmentDelta)

        val gaining = listOf(TrendPoint(today.minusDays(7), 70.0, 70.0), TrendPoint(today, 70.3, 70.3))
        assertEquals(0, FoodCoach.weeklyCheckIn(gaining, FoodDirection.GAIN, today, null, today.minusDays(10))!!.adjustmentDelta)

        assertNull(FoodCoach.weeklyCheckIn(flat, FoodDirection.LOSE, today, today.minusDays(3).toEpochDay(), today.minusDays(30)))
        assertNull(FoodCoach.weeklyCheckIn(flat, FoodDirection.LOSE, today, null, today.minusDays(2)))
    }

    @Test
    fun catalogSearchAndOpenFoodFacts() {
        assertTrue(FoodCatalog.search("adobo").map { it.name }.containsAll(listOf("Chicken adobo", "Pork adobo")))
        assertEquals(FoodCatalog.foods.size, FoodCatalog.search("  ").size)
        assertEquals(FoodCatalog.foods.size, FoodCatalog.foods.map { it.key }.toSet().size)

        val body = """
            {"code":"4800016","status":1,"product":{"product_name":"Choco Wafer","brands":"Acme, Other",
             "serving_size":"30 g","serving_quantity":30,
             "nutriments":{"energy-kcal_100g":500,"proteins_100g":6,"carbohydrates_100g":60,"fat_100g":25}}}
        """.trimIndent()
        val food = OpenFoodFactsParser.product(body)
        assertNotNull(food)
        assertEquals("off:4800016", food!!.key)
        assertEquals("Acme", food.brand)
        assertEquals("30 g", food.servingLabel)
        assertEquals(150.0, food.kcal, 0.01)
        assertEquals(1.8, food.proteinG, 0.01)
        assertNull(OpenFoodFactsParser.product("""{"status":0}"""))
        val search = OpenFoodFactsParser.search(
            """{"products":[{"code":"1","product_name":"Milk","nutriments":{"energy-kcal_100g":64}},{"code":"2","product_name":"No data"}]}"""
        )
        assertEquals(listOf("Milk"), search.map { it.name })
        assertEquals("100 g", search.single().servingLabel)
    }
}
