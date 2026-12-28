package com.sixeven.liftlog.ui.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.ActivityLevel
import com.sixeven.liftlog.data.model.Profile
import com.sixeven.liftlog.data.model.Sex
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.data.repository.BodyRepository
import com.sixeven.liftlog.data.repository.FoodRepository
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.domain.body.BodyInput
import com.sixeven.liftlog.domain.body.BodyMetrics
import com.sixeven.liftlog.domain.food.CheckIn
import com.sixeven.liftlog.domain.food.CoachTip
import com.sixeven.liftlog.domain.food.DayTotals
import com.sixeven.liftlog.domain.food.FoodCoach
import com.sixeven.liftlog.domain.food.FoodEntry
import com.sixeven.liftlog.domain.food.FoodItem
import com.sixeven.liftlog.domain.food.Meal
import com.sixeven.liftlog.domain.food.NutritionCalculator
import com.sixeven.liftlog.domain.food.TargetsResult
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FoodUiState(
    val day: LocalDate = LocalDate.now(),
    val entries: List<FoodEntry> = emptyList(),
    val totals: DayTotals = DayTotals(),
    val targets: TargetsResult? = null,
    val tips: List<CoachTip> = emptyList(),
    val checkIn: CheckIn? = null,
    val profile: Profile? = null,
    val unit: WeightUnit = WeightUnit.KG,
    val heightCm: Double? = null,
    val latestWeightKg: Double? = null,
    val message: String? = null,
    val isLoading: Boolean = true
) {
    val isToday: Boolean get() = day == LocalDate.now()
    fun mealEntries(meal: Meal) = entries.filter { it.meal == meal }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FoodViewModel @Inject constructor(
    private val foodRepository: FoodRepository,
    private val profileRepository: ProfileRepository,
    bodyRepository: BodyRepository
) : ViewModel() {
    private val day = MutableStateFlow(LocalDate.now())
    private val _uiState = MutableStateFlow(FoodUiState())
    val uiState: StateFlow<FoodUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                day.flatMapLatest { date -> foodRepository.entries(date).map { date to it } },
                profileRepository.profile,
                bodyRepository.measurements,
                foodRepository.firstLoggedDay
            ) { (date, entries), profile, measurements, firstDay ->
                val targets = FoodRepository.targetsFor(profile, measurements)
                val totals = DayTotals.of(entries)
                val today = LocalDate.now()
                val ready = (targets as? TargetsResult.Ready)?.targets
                val tips = if (ready != null && date == today) {
                    FoodCoach.dailyTips(ready, totals, entries.size, LocalTime.now().hour)
                } else {
                    emptyList()
                }
                val trend = BodyMetrics.trend(measurements.map { BodyMetrics.localDate(it.recordedAt) to it.weightKg })
                val checkIn = if (ready != null && date == today && firstDay != null) {
                    FoodCoach.weeklyCheckIn(trend, ready.direction, today, profile?.lastCheckInDay, firstDay)
                } else {
                    null
                }
                FoodUiState(
                    day = date,
                    entries = entries,
                    totals = totals,
                    targets = targets,
                    tips = tips,
                    checkIn = checkIn,
                    profile = profile,
                    unit = profile?.unit ?: WeightUnit.KG,
                    heightCm = profile?.heightCm,
                    latestWeightKg = trend.lastOrNull()?.trendKg,
                    isLoading = false
                )
            }.collect { state -> _uiState.update { state.copy(message = it.message) } }
        }
    }

    fun previousDay() = day.update { it.minusDays(1) }

    fun nextDay() = day.update { if (it < LocalDate.now()) it.plusDays(1) else it }

    fun goToToday() = day.update { LocalDate.now() }

    /** Adds a coach suggestion: one serving, to the meal for this time of day. */
    fun quickLog(food: FoodItem) {
        val meal = if (_uiState.value.isToday) Meal.forTime() else Meal.SNACKS
        launchAction("Added ${food.name} to ${meal.title}") { foodRepository.log(food, 1.0, meal, day.value) }
    }

    fun updateEntry(entry: FoodEntry, servings: Double, meal: Meal) =
        launchAction(null) { foodRepository.update(entry.id, servings, meal) }

    fun deleteEntry(entry: FoodEntry) = launchAction("Removed ${entry.food.name}") { foodRepository.delete(entry.id) }

    /** Accepts the weekly check-in, changing the target by its proposed amount. */
    fun answerCheckIn(apply: Boolean) {
        val checkIn = _uiState.value.checkIn ?: return
        val today = LocalDate.now().toEpochDay()
        launchAction(if (apply && checkIn.adjustmentDelta != 0) "Target updated" else null) {
            profileRepository.updateProfile { profile ->
                profile.copy(
                    lastCheckInDay = today,
                    calorieAdjustment = if (apply) {
                        (profile.calorieAdjustment + checkIn.adjustmentDelta)
                            .coerceIn(-NutritionCalculator.MAX_ADJUSTMENT, NutritionCalculator.MAX_ADJUSTMENT)
                    } else {
                        profile.calorieAdjustment
                    }
                )
            }
        }
    }

    /** Saves the target setup. Returns an error message instead of saving when the age is invalid. */
    fun saveSetup(activity: ActivityLevel, ageText: String, sex: Sex?, onSaved: () -> Unit) {
        val parsed = BodyInput.parse("", "", "", ageText, _uiState.value.unit)
        if (parsed.error != null) {
            _uiState.update { it.copy(message = parsed.error) }
            return
        }
        launchAction(null) {
            profileRepository.updateProfile {
                it.copy(activityLevel = activity, birthYear = parsed.birthYear ?: it.birthYear, sex = sex ?: it.sex)
            }
            onSaved()
        }
    }

    fun resetAdjustment() = launchAction("Check-in changes cleared") {
        profileRepository.updateProfile { it.copy(calorieAdjustment = 0) }
    }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }

    private fun launchAction(success: String?, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (success != null) _uiState.update { it.copy(message = success) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(message = exception.message ?: "Something went wrong. Please try again.") }
            }
        }
    }
}
