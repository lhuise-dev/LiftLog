package com.sixeven.liftlog.ui.bodypart

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.Exercise
import com.sixeven.liftlog.data.repository.CatalogRepository
import com.sixeven.liftlog.data.repository.ExerciseMedia
import com.sixeven.liftlog.data.repository.ExerciseRepository
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.domain.catalog.BodyPart
import com.sixeven.liftlog.domain.catalog.RepSchemes
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseRowItem(
    val exercise: Exercise,
    val thumbnail: String?,
    val schemeLabel: String
)

data class BodyPartUiState(
    val part: BodyPart = BodyPart.CHEST,
    val all: List<ExerciseRowItem> = emptyList(),
    val visible: List<ExerciseRowItem> = emptyList(),
    val subMuscles: List<String> = emptyList(),
    val equipment: List<String> = emptyList(),
    val selectedMuscle: String? = null,
    val selectedEquipment: String? = null,
    val query: String = "",
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class BodyPartViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    exerciseRepository: ExerciseRepository,
    private val catalogRepository: CatalogRepository,
    private val media: ExerciseMedia,
    profileRepository: ProfileRepository
) : ViewModel() {
    private val part = BodyPart.fromId(savedStateHandle["partId"]) ?: BodyPart.CHEST
    private val _uiState = MutableStateFlow(BodyPartUiState(part = part))
    val uiState: StateFlow<BodyPartUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(exerciseRepository.exercises, profileRepository.profile) { exercises, profile ->
                exercises to profile
            }.collect { (exercises, profile) ->
                val inPart = exercises.filter { it in part }
                // Exercises with illustrations first, so the list feels visual.
                    .sortedWith(compareBy<Exercise> { it.framePaths.isEmpty() }.thenBy { it.name.lowercase() })
                val items = inPart.map { exercise ->
                    ExerciseRowItem(
                        exercise = exercise,
                        thumbnail = media.thumbnail(exercise),
                        schemeLabel = RepSchemes.forGoal(exercise, profile?.trainingGoal, profile?.experience).headline
                    )
                }
                _uiState.update {
                    it.copy(
                        all = items,
                        subMuscles = part.subMuscles(exercises),
                        equipment = inPart.map(Exercise::equipment).filter(String::isNotBlank).distinct().sorted(),
                        isLoading = it.isLoading && items.isEmpty()
                    ).filtered()
                }
            }
        }
        refresh(force = false)
    }

    fun selectMuscle(muscle: String?) = _uiState.update { it.copy(selectedMuscle = muscle).filtered() }

    fun selectEquipment(equipment: String?) = _uiState.update { it.copy(selectedEquipment = equipment).filtered() }

    fun updateQuery(query: String) = _uiState.update { it.copy(query = query).filtered() }

    fun refresh(force: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(error = null) }
            try {
                if (force) catalogRepository.refresh() else catalogRepository.refreshIfCatalogEmpty()
                _uiState.update { it.copy(isLoading = false) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("BodyPartViewModel", "Could not load exercises.", exception)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = "Couldn't download exercises. Check your connection and try again."
                    )
                }
            }
        }
    }

    private fun BodyPartUiState.filtered(): BodyPartUiState {
        val search = query.trim()
        return copy(
            visible = all.filter { item ->
                val e = item.exercise
                (selectedMuscle == null || selectedMuscle in e.primaryMuscles) &&
                    (selectedEquipment == null || e.equipment == selectedEquipment) &&
                    (search.isEmpty() || e.name.contains(search, ignoreCase = true))
            }
        )
    }
}
