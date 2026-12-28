package com.sixeven.liftlog.ui.workout

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.Exercise
import com.sixeven.liftlog.data.repository.CatalogRepository
import com.sixeven.liftlog.data.repository.ExerciseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExerciseLibraryUiState(
    val exercises: List<Exercise> = emptyList(),
    val filteredExercises: List<Exercise> = emptyList(),
    val query: String = "",
    val selectedMuscle: String? = null,
    val selectedEquipment: String? = null,
    val muscles: List<String> = emptyList(),
    val equipmentOptions: List<String> = emptyList(),
    val catalogAvailable: Boolean = false,
    val isRefreshing: Boolean = false,
    val showCustomExerciseDialog: Boolean = false,
    val customName: String = "",
    val customMuscle: String = "",
    val customEquipment: String = "",
    val error: String? = null
)

@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(ExerciseLibraryUiState())
    val uiState: StateFlow<ExerciseLibraryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            exerciseRepository.exercises.collect { exercises ->
                _uiState.update { current ->
                    current.copy(
                        exercises = exercises,
                        catalogAvailable = exercises.any { !it.isCustom }
                    ).filtered()
                }
            }
        }
        viewModelScope.launch {
            loadCatalogIfNeeded()
        }
    }

    fun updateQuery(value: String) {
        _uiState.update { it.copy(query = value).filtered() }
    }

    fun selectMuscle(value: String?) {
        _uiState.update { it.copy(selectedMuscle = value).filtered() }
    }

    fun selectEquipment(value: String?) {
        _uiState.update { it.copy(selectedEquipment = value).filtered() }
    }

    fun openCustomExerciseDialog() {
        _uiState.update {
            it.copy(showCustomExerciseDialog = true, error = null)
        }
    }

    fun closeCustomExerciseDialog() {
        _uiState.update {
            it.copy(showCustomExerciseDialog = false, error = null)
        }
    }

    fun updateCustomName(value: String) {
        _uiState.update { it.copy(customName = value, error = null) }
    }

    fun updateCustomMuscle(value: String) {
        _uiState.update { it.copy(customMuscle = value, error = null) }
    }

    fun updateCustomEquipment(value: String) {
        _uiState.update { it.copy(customEquipment = value, error = null) }
    }

    fun saveCustomExercise() {
        val current = _uiState.value
        viewModelScope.launch {
            try {
                exerciseRepository.createCustomExercise(
                    current.customName,
                    current.customMuscle,
                    current.customEquipment
                )
                _uiState.update {
                    it.copy(
                        showCustomExerciseDialog = false,
                        customName = "",
                        customMuscle = "",
                        customEquipment = "",
                        error = null
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ExerciseLibraryViewModel", "Could not save custom exercise.", exception)
                _uiState.update {
                    it.copy(error = exception.message ?: "Could not save custom exercise.")
                }
            }
        }
    }

    fun refreshCatalog() {
        viewModelScope.launch {
            refreshCatalogInternal(forceRefresh = true)
        }
    }

    private suspend fun loadCatalogIfNeeded() {
        refreshCatalogInternal(forceRefresh = false)
    }

    private suspend fun refreshCatalogInternal(forceRefresh: Boolean) {
        _uiState.update { it.copy(isRefreshing = true, error = null) }
        try {
            if (forceRefresh) {
                catalogRepository.refresh()
            } else {
                catalogRepository.refreshIfCatalogEmpty()
            }
            _uiState.update { it.copy(isRefreshing = false) }
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            Log.e("ExerciseLibraryViewModel", "Could not refresh the exercise catalog.", exception)
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    error = exception.message ?: "Could not download the exercise catalog."
                )
            }
        }
    }

    private fun ExerciseLibraryUiState.filtered(): ExerciseLibraryUiState {
        val search = query.trim()
        val results = exercises.filter { exercise ->
            val matchesQuery = search.isBlank() ||
                exercise.name.contains(search, ignoreCase = true) ||
                exercise.equipment.contains(search, ignoreCase = true) ||
                exercise.primaryMuscles.any { it.contains(search, ignoreCase = true) } ||
                exercise.secondaryMuscles.any { it.contains(search, ignoreCase = true) }
            val matchesMuscle = selectedMuscle == null ||
                selectedMuscle in exercise.primaryMuscles ||
                selectedMuscle in exercise.secondaryMuscles
            val matchesEquipment =
                selectedEquipment == null || selectedEquipment == exercise.equipment
            matchesQuery && matchesMuscle && matchesEquipment
        }
        return copy(
            filteredExercises = results,
            muscles = exercises.flatMap { it.primaryMuscles + it.secondaryMuscles }
                .distinct()
                .sorted(),
            equipmentOptions = exercises.map { it.equipment }.distinct().sorted()
        )
    }
}

data class ExerciseDetailUiState(
    val exercise: Exercise? = null,
    val frameSources: List<String> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    savedStateHandle: androidx.lifecycle.SavedStateHandle,
    exerciseRepository: ExerciseRepository,
    private val supabase: com.sixeven.liftlog.data.remote.SupabaseClientProvider
) : ViewModel() {
    private val slug: String = checkNotNull(savedStateHandle["slug"])
    private val _uiState = MutableStateFlow(ExerciseDetailUiState())
    val uiState: StateFlow<ExerciseDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            exerciseRepository.exercise(slug).collect { exercise ->
                _uiState.value = ExerciseDetailUiState(
                    exercise = exercise,
                    frameSources = exercise?.framePaths.orEmpty().mapNotNull { path ->
                        supabase.publicStorageUrl("exercise-media", path)
                    },
                    isLoading = false
                )
            }
        }
    }
}
