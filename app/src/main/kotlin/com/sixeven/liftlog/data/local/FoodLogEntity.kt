package com.sixeven.liftlog.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.sixeven.liftlog.domain.food.FoodEntry
import com.sixeven.liftlog.domain.food.FoodItem
import com.sixeven.liftlog.domain.food.FoodSource
import com.sixeven.liftlog.domain.food.Meal
import kotlinx.coroutines.flow.Flow

/** One logged food, with its nutrition copied in so history never changes. */
@Entity(tableName = "food_log", indices = [Index("epochDay"), Index("foodKey")])
data class FoodLogEntity(
    @PrimaryKey val id: String,
    val epochDay: Long,
    val meal: String,
    val foodKey: String,
    val name: String,
    val brand: String?,
    val servingLabel: String,
    val servings: Double,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val loggedAt: Long
) {
    fun toModel() = FoodEntry(
        id = id,
        epochDay = epochDay,
        meal = Meal.fromName(meal),
        food = FoodItem(
            key = foodKey,
            name = name,
            servingLabel = servingLabel,
            kcal = kcal,
            proteinG = proteinG,
            carbsG = carbsG,
            fatG = fatG,
            brand = brand,
            source = when {
                foodKey.startsWith("off:") -> FoodSource.OPEN_FOOD_FACTS
                foodKey.startsWith("quick:") -> FoodSource.QUICK_ADD
                else -> FoodSource.BUILT_IN
            }
        ),
        servings = servings,
        loggedAt = loggedAt
    )

    companion object {
        fun fromModel(entry: FoodEntry) = FoodLogEntity(
            id = entry.id,
            epochDay = entry.epochDay,
            meal = entry.meal.name,
            foodKey = entry.food.key,
            name = entry.food.name,
            brand = entry.food.brand,
            servingLabel = entry.food.servingLabel,
            servings = entry.servings,
            kcal = entry.food.kcal,
            proteinG = entry.food.proteinG,
            carbsG = entry.food.carbsG,
            fatG = entry.food.fatG,
            loggedAt = entry.loggedAt
        )
    }
}

@Dao
interface FoodLogDao {
    @Query("SELECT * FROM food_log WHERE epochDay = :day ORDER BY loggedAt ASC")
    fun observeDay(day: Long): Flow<List<FoodLogEntity>>

    /** The latest entry for each food, newest first. */
    @Query(
        """
        SELECT * FROM food_log WHERE loggedAt IN (SELECT MAX(loggedAt) FROM food_log GROUP BY foodKey)
        ORDER BY loggedAt DESC LIMIT :limit
        """
    )
    fun observeRecent(limit: Int): Flow<List<FoodLogEntity>>

    @Query("SELECT MIN(epochDay) FROM food_log")
    fun observeFirstDay(): Flow<Long?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entity: FoodLogEntity)

    @Query("UPDATE food_log SET servings = :servings, meal = :meal WHERE id = :id")
    suspend fun update(id: String, servings: Double, meal: String)

    @Query("DELETE FROM food_log WHERE id = :id")
    suspend fun delete(id: String)
}
