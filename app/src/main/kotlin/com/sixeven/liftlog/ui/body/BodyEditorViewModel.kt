package com.sixeven.liftlog.ui.body

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.data.repository.BodyRepository
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.domain.body.BodyInput
import com.sixeven.liftlog.domain.body.BodyMetrics
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The measurements and goal-weight forms. Text fields hold what the user typed. */
data class BodyEditorState(
    val unit: WeightUnit = WeightUnit.KG,
    val imperial: Boolean = false,
    /** Height in cm as text; the feet/inches fields convert into it. */
    val height: String = "",
    val weight: String = "",
    val waist: String = "",
    val goalWeight: String = "",
    /** What was saved when the form opened, to tell real changes apart. */
    val savedHeightCm: Double? = null,
    val latestKg: Double? = null,
    val latestDate: LocalDate? = null,
    val todayWaistCm: Double? = null,
    val goalKg: Double? = null,
    val isSaving: Boolean = false,
    val error: String? = null
)

/**
 * Edits height, weight, waist and goal weight from a bottom sheet and saves
 * them straight away, so the BMI updates as soon as the sheet closes.
 */
@HiltViewModel
class BodyEditorViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val bodyRepository: BodyRepository
) : ViewModel() {
    private val _state = MutableStateFlow(BodyEditorState())
    val state: StateFlow<BodyEditorState> = _state.asStateFlow()

    /** Fills the form from what is saved. Call each time a sheet opens. */
    fun start() {
        viewModelScope.launch {
            val profile = profileRepository.profile.firstOrNull()
            val unit = profile?.unit ?: WeightUnit.KG
            val imperial = profileRepository.imperialLengths.first() ?: (unit == WeightUnit.LB)
            val latest = bodyRepository.measurements.first().lastOrNull()
            val latestDate = latest?.let { BodyMetrics.localDate(it.recordedAt) }
            val todayWaist = latest?.waistCm?.takeIf { latestDate == LocalDate.now() && it in BodyInput.WAIST_RANGE_CM }
            _state.value = BodyEditorState(
                unit = unit,
                imperial = imperial,
                height = BodyInput.heightText(profile?.heightCm),
                weight = BodyInput.weightText(latest?.weightKg, unit),
                waist = BodyInput.lengthText(todayWaist, imperial),
                goalWeight = BodyInput.weightText(profile?.goalWeightKg, unit),
                savedHeightCm = profile?.heightCm,
                latestKg = latest?.weightKg,
                latestDate = latestDate,
                todayWaistCm = todayWaist,
                goalKg = profile?.goalWeightKg
            )
        }
    }

    fun updateHeight(cmText: String) = _state.update { it.copy(height = cmText, error = null) }
    fun updateWeight(value: String) = _state.update { it.copy(weight = value, error = null) }
    fun updateWaist(value: String) = _state.update { it.copy(waist = value, error = null) }
    fun updateGoalWeight(value: String) = _state.update { it.copy(goalWeight = value, error = null) }

    /** Switches between cm and feet/inches, converting the waist being typed. */
    fun setImperial(imperial: Boolean) {
        _state.update { state ->
            if (state.imperial == imperial) return@update state
            val waistCm = BodyInput.parseMeasurements("", "", state.waist, state.unit, state.imperial).waistCm
            state.copy(imperial = imperial, waist = waistCm?.let { BodyInput.lengthText(it, imperial) } ?: state.waist)
        }
        viewModelScope.launch { profileRepository.setImperialLengths(imperial) }
    }

    fun saveMeasurements(onSaved: () -> Unit) {
        val current = _state.value
        val input = BodyInput.parseMeasurements(current.height, current.weight, current.waist, current.unit, current.imperial)
        if (input.error != null) {
            _state.update { it.copy(error = input.error) }
            return
        }
        val heightChanged = !sameValue(input.heightCm, current.savedHeightCm, 0.05)
        val weightKg = input.weightKg
        // Re-saving the weight that is already shown is not a new weigh-in.
        val weightChanged = weightKg != null && !sameValue(weightKg, current.latestKg, 0.05)
        val waistChanged = !sameValue(input.waistCm, current.todayWaistCm, 0.05)
        launchSave(onSaved) {
            if (heightChanged) profileRepository.updateProfile { it.copy(heightCm = input.heightCm) }
            if (weightKg != null && (weightChanged || waistChanged)) bodyRepository.logWeight(weightKg, input.waistCm)
        }
    }

    fun saveGoal(onSaved: () -> Unit) {
        val current = _state.value
        val parsed = BodyInput.parse("", "", current.goalWeight, "", current.unit)
        if (parsed.error != null) {
            _state.update { it.copy(error = parsed.error) }
            return
        }
        launchSave(onSaved) { profileRepository.updateProfile { it.copy(goalWeightKg = parsed.goalWeightKg) } }
    }

    fun clearGoal(onSaved: () -> Unit) {
        launchSave(onSaved) { profileRepository.updateProfile { it.copy(goalWeightKg = null) } }
    }

    private fun launchSave(onSaved: () -> Unit, block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, error = null) }
            try {
                block()
                _state.update { it.copy(isSaving = false) }
                onSaved()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _state.update { it.copy(isSaving = false, error = exception.message ?: "Could not save. Please try again.") }
            }
        }
    }

    private fun sameValue(a: Double?, b: Double?, tolerance: Double): Boolean =
        if (a == null || b == null) a == b else kotlin.math.abs(a - b) < tolerance
}
