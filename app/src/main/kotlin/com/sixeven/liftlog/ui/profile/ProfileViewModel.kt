package com.sixeven.liftlog.ui.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.ExperienceLevel
import com.sixeven.liftlog.data.model.Profile
import com.sixeven.liftlog.data.model.Sex
import com.sixeven.liftlog.domain.body.BodyInput
import com.sixeven.liftlog.data.model.TrainingGoal
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.data.model.AvatarPreset
import com.sixeven.liftlog.data.model.AvatarPresetDefaults
import com.sixeven.liftlog.data.repository.AvatarRepository
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.data.repository.ProgressRepository
import com.sixeven.liftlog.domain.profile.NicknameValidator
import com.sixeven.liftlog.domain.points.RankProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class ProfileUiState(
    val nickname: String = "",
    val avatarId: String = AvatarPresetDefaults.all.first().id,
    val avatarPresets: List<AvatarPreset> = AvatarPresetDefaults.all,
    val unit: WeightUnit = WeightUnit.KG,
    val defaultRestSeconds: Int = 90,
    val weeklyGoal: Int = 3,
    val goal: TrainingGoal? = null,
    val experience: ExperienceLevel? = null,
    val height: String = "",
    val goalWeight: String = "",
    val age: String = "",
    /** Current weight; prefilled from the latest weigh-in. */
    val weight: String = "",
    val weightEdited: Boolean = false,
    val latestWeightKg: Double? = null,
    val sex: Sex? = null,
    val rankProgress: RankProgress? = null,
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val savedConfirmation: Boolean = false,
    val resetComplete: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: ProfileRepository,
    private val bodyRepository: com.sixeven.liftlog.data.repository.BodyRepository,
    avatarRepository: AvatarRepository,
    private val progressRepository: ProgressRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.profile.collect { profile ->
                if (profile != null) {
                    _uiState.update {
                        it.copy(
                            nickname = profile.nickname,
                            avatarId = profile.avatarId,
                            unit = profile.unit,
                            defaultRestSeconds = profile.defaultRestSeconds,
                            weeklyGoal = profile.weeklyGoal,
                            goal = profile.trainingGoal,
                            experience = profile.experience,
                            height = BodyInput.heightText(profile.heightCm),
                            goalWeight = BodyInput.weightText(profile.goalWeightKg, profile.unit),
                            age = BodyInput.ageText(profile.birthYear),
                            sex = profile.sex,
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        }
        viewModelScope.launch {
            bodyRepository.measurements.collect { entries ->
                val latest = entries.lastOrNull()?.weightKg
                _uiState.update {
                    it.copy(
                        latestWeightKg = latest,
                        weight = if (it.weightEdited) it.weight else BodyInput.weightText(latest, it.unit)
                    )
                }
            }
        }
        viewModelScope.launch {
            avatarRepository.presets.collect { presets ->
                if (presets.isNotEmpty()) {
                    _uiState.update {
                        it.copy(
                            avatarPresets = presets,
                            avatarId = presets.firstOrNull { preset ->
                                preset.id == it.avatarId
                            }?.id ?: presets.first().id
                        )
                        }
                }
                viewModelScope.launch {
                        progressRepository.rankProgress.collect { progress ->
                            _uiState.update { it.copy(rankProgress = progress) }
                        }
                }
            }
        }
    }

    fun updateNickname(value: String) = _uiState.update {
        it.copy(nickname = value, error = null)
    }

    fun selectAvatar(avatarId: String) {
        if (_uiState.value.avatarPresets.none { it.id == avatarId }) return
        _uiState.update { it.copy(avatarId = avatarId) }
    }

    fun consumeSavedConfirmation() = _uiState.update { it.copy(savedConfirmation = false) }

    /** Switching units converts the goal weight being edited so it keeps its meaning. */
    fun selectUnit(unit: WeightUnit) = _uiState.update { state ->
        if (state.unit == unit) return@update state
        val parsed = BodyInput.parse("", state.weight, state.goalWeight, "", state.unit)
        state.copy(
            unit = unit,
            goalWeight = parsed.goalWeightKg?.let { BodyInput.weightText(it, unit) } ?: state.goalWeight,
            weight = parsed.weightKg?.let { BodyInput.weightText(it, unit) } ?: state.weight
        )
    }

    fun updateHeight(value: String) = _uiState.update { it.copy(height = value, error = null, savedConfirmation = false) }
    fun updateGoalWeight(value: String) = _uiState.update { it.copy(goalWeight = value, error = null, savedConfirmation = false) }
    fun updateWeight(value: String) = _uiState.update { it.copy(weight = value, weightEdited = true, error = null, savedConfirmation = false) }
    fun updateAge(value: String) = _uiState.update { it.copy(age = value, error = null, savedConfirmation = false) }
    fun selectSex(sex: Sex) = _uiState.update { it.copy(sex = sex, savedConfirmation = false) }

    /** Picking a goal also moves the rest timer to that goal's typical rest; it stays editable. */
    fun selectGoal(goal: TrainingGoal) = _uiState.update {
        it.copy(goal = goal, defaultRestSeconds = goal.defaultRestSeconds, savedConfirmation = false)
    }

    fun selectExperience(experience: ExperienceLevel) = _uiState.update {
        it.copy(experience = experience, savedConfirmation = false)
    }

    fun updateRestSeconds(value: String) {
        val seconds = value.filter(Char::isDigit).take(3).toIntOrNull() ?: 0
        if (seconds in 0..600) {
            _uiState.update { it.copy(defaultRestSeconds = seconds) }
        }
    }

    fun updateWeeklyGoal(value: String) {
        val goal = value.filter(Char::isDigit).take(2).toIntOrNull() ?: 1
        if (goal in 1..14) _uiState.update { it.copy(weeklyGoal = goal) }
    }

    fun save() {
        val current = _uiState.value
        val nickname = NicknameValidator.normalize(current.nickname)
        if (nickname == null) {
            _uiState.update { it.copy(error = "Nickname must be 2 to 20 characters.") }
            return
        }
        val body = BodyInput.parse(current.height, current.weight, current.goalWeight, current.age, current.unit)
        if (body.error != null) {
            _uiState.update { it.copy(error = body.error) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, savedConfirmation = false, error = null) }
            var profileSaved = false
            try {
                val existing = repository.profile.firstOrNull()
                    ?: throw IllegalStateException("Profile is not available.")
                repository.saveProfile(
                    Profile(
                        nickname = nickname,
                        avatarId = current.avatarId,
                        unit = current.unit,
                        defaultRestSeconds = current.defaultRestSeconds,
                        weeklyGoal = current.weeklyGoal,
                        createdAt = existing.createdAt,
                        trainingGoal = current.goal ?: existing.trainingGoal,
                        experience = current.experience ?: existing.experience,
                        heightCm = body.heightCm,
                        birthYear = body.birthYear,
                        sex = current.sex,
                        goalWeightKg = body.goalWeightKg
                    )
                )
                profileSaved = true
                val newWeight = body.weightKg
                val latest = current.latestWeightKg
                if (newWeight != null && (latest == null || kotlin.math.abs(newWeight - latest) > 0.05)) {
                    bodyRepository.logWeight(newWeight, null)
                }
                _uiState.update { it.copy(weightEdited = false) }
                if (existing.weeklyGoal != current.weeklyGoal) {
                    progressRepository.recalculateAllPointsAndRecords()
                }
                _uiState.update { it.copy(isSaving = false, savedConfirmation = true) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ProfileViewModel", "Could not save profile settings.", exception)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = if (profileSaved) {
                            "Settings were saved, but progress could not be recalculated."
                        } else {
                            "Could not save settings. Please try again."
                        }
                    )
                }
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            try {
                repository.resetAllData()
                _uiState.update { it.copy(resetComplete = true, error = null) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ProfileViewModel", "Could not reset local data.", exception)
                _uiState.update {
                    it.copy(error = "Could not reset data. Please try again.")
                }
            }
        }
    }
}
