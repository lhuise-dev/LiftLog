package com.sixeven.liftlog.ui.onboarding

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.Profile
import com.sixeven.liftlog.data.model.AvatarPreset
import com.sixeven.liftlog.data.model.AvatarPresetDefaults
import com.sixeven.liftlog.data.model.ExperienceLevel
import com.sixeven.liftlog.data.model.TrainingGoal
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.data.repository.AvatarRepository
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.domain.profile.NicknameValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val nickname: String = "",
    val avatarId: String = AvatarPresetDefaults.all.first().id,
    val avatarPresets: List<AvatarPreset> = AvatarPresetDefaults.all,
    val unit: WeightUnit = WeightUnit.KG,
    val goal: TrainingGoal = TrainingGoal.DEFAULT,
    val experience: ExperienceLevel = ExperienceLevel.DEFAULT,
    val error: String? = null,
    val isSaving: Boolean = false,
    val isComplete: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val repository: ProfileRepository,
    avatarRepository: AvatarRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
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
            }
        }
    }

    fun updateNickname(nickname: String) {
        _uiState.update { it.copy(nickname = nickname, error = null) }
    }

    fun selectAvatar(avatarId: String) {
        if (_uiState.value.avatarPresets.none { it.id == avatarId }) return
        _uiState.update { it.copy(avatarId = avatarId) }
    }

    fun selectGoal(goal: TrainingGoal) {
        _uiState.update { it.copy(goal = goal) }
    }

    fun selectExperience(experience: ExperienceLevel) {
        _uiState.update { it.copy(experience = experience) }
    }

    fun selectUnit(unit: WeightUnit) {
        _uiState.update { it.copy(unit = unit) }
    }

    fun saveProfile() {
        val current = _uiState.value
        val nickname = NicknameValidator.normalize(current.nickname)
        if (nickname == null) {
            _uiState.update {
                it.copy(error = "Nickname must be 2 to 20 characters.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                repository.saveProfile(
                    Profile(
                        nickname = nickname,
                        avatarId = current.avatarId,
                        unit = current.unit,
                        // Rest timer starts at the typical rest for the chosen goal.
                        defaultRestSeconds = current.goal.defaultRestSeconds,
                        trainingGoal = current.goal,
                        experience = current.experience
                    )
                )
                _uiState.update { it.copy(isSaving = false, isComplete = true) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("OnboardingViewModel", "Could not save the profile.", exception)
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        error = "Could not save your profile. Please try again."
                    )
                }
            }
        }
    }
}
