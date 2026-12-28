package com.sixeven.liftlog.data.repository

import com.sixeven.liftlog.data.local.FoodLogDao
import com.sixeven.liftlog.data.local.FoodLogEntity
import com.sixeven.liftlog.data.model.BodyMeasurement
import com.sixeven.liftlog.data.model.Profile
import com.sixeven.liftlog.data.remote.OpenFoodFactsClient
import com.sixeven.liftlog.domain.body.BodyMetrics
import com.sixeven.liftlog.domain.food.FoodEntry
import com.sixeven.liftlog.domain.food.FoodItem
import com.sixeven.liftlog.domain.food.Meal
import com.sixeven.liftlog.domain.food.NutritionCalculator
import com.sixeven.liftlog.domain.food.NutritionInput
import com.sixeven.liftlog.domain.food.TargetsResult
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class FoodRepository @Inject constructor(
    private val foodLogDao: FoodLogDao,
    private val profileRepository: ProfileRepository,
    private val bodyRepository: BodyRepository,
    private val openFoodFacts: OpenFoodFactsClient
) {
    fun entries(day: LocalDate): Flow<List<FoodEntry>> =
        foodLogDao.observeDay(day.toEpochDay()).map { rows -> rows.map { it.toModel() } }

    /** Foods logged before, newest first, one per food. */
    val recentFoods: Flow<List<FoodItem>> =
        foodLogDao.observeRecent(RECENT_LIMIT).map { rows -> rows.map { it.toModel().food }.distinctBy { it.key } }

    val firstLoggedDay: Flow<LocalDate?> = foodLogDao.observeFirstDay().map { it?.let(LocalDate::ofEpochDay) }

    /** Daily targets from the profile and the weight trend. */
    val targets: Flow<TargetsResult> =
        combine(profileRepository.profile, bodyRepository.measurements) { profile, measurements ->
            targetsFor(profile, measurements)
        }

    suspend fun log(food: FoodItem, servings: Double, meal: Meal, day: LocalDate) {
        require(servings > 0 && servings <= MAX_SERVINGS) { "Enter between 0.1 and $MAX_SERVINGS servings." }
        foodLogDao.save(
            FoodLogEntity.fromModel(
                FoodEntry(
                    id = UUID.randomUUID().toString(),
                    epochDay = day.toEpochDay(),
                    meal = meal,
                    food = food,
                    servings = servings,
                    loggedAt = System.currentTimeMillis()
                )
            )
        )
    }

    suspend fun update(id: String, servings: Double, meal: Meal) {
        require(servings > 0 && servings <= MAX_SERVINGS) { "Enter between 0.1 and $MAX_SERVINGS servings." }
        foodLogDao.update(id, servings, meal.name)
    }

    suspend fun delete(id: String) = foodLogDao.delete(id)

    suspend fun lookupBarcode(barcode: String): FoodItem? = openFoodFacts.product(barcode)

    suspend fun searchOnline(query: String): List<FoodItem> = openFoodFacts.search(query)

    companion object {
        const val RECENT_LIMIT = 30
        const val MAX_SERVINGS = com.sixeven.liftlog.domain.food.FoodLimits.MAX_SERVINGS

        fun targetsFor(profile: Profile?, measurements: List<BodyMeasurement>): TargetsResult {
            val trend = BodyMetrics.trend(measurements.map { BodyMetrics.localDate(it.recordedAt) to it.weightKg })
            return NutritionCalculator.calculate(
                NutritionInput(
                    weightKg = trend.lastOrNull()?.trendKg,
                    heightCm = profile?.heightCm,
                    age = BodyMetrics.age(profile?.birthYear),
                    sex = profile?.sex,
                    activity = profile?.activityLevel,
                    trainingGoal = profile?.trainingGoal,
                    goalWeightKg = profile?.goalWeightKg,
                    adjustmentKcal = profile?.calorieAdjustment ?: 0
                )
            )
        }
    }
}
