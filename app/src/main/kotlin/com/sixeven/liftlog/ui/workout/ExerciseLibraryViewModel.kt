package com.sixeven.liftlog.ui.workout

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.Exercise
import com.sixeven.liftlog.data.model.ExperienceLevel
import com.sixeven.liftlog.data.model.TrainingGoal
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.data.repository.CatalogRepository
import com.sixeven.liftlog.data.repository.ExerciseMedia
import com.sixeven.liftlog.data.repository.ExerciseRepository
import com.sixeven.liftlog.data.repository.WorkoutRepository
import com.sixeven.liftlog.domain.catalog.BodyPart
import com.sixeven.liftlog.domain.catalog.RepScheme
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
    val goal: TrainingGoal? = null,
    val experience: ExperienceLevel? = null,
    val error: String? = null
) {
    /** The sets × reps badge for a row, matched to the user's goal. */
    fun schemeLabel(exercise: Exercise): String =
        if (exercise.isCustom) "Custom" else RepSchemes.forGoal(exercise, goal, experience).headline
}

@HiltViewModel
class ExerciseLibraryViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val catalogRepository: CatalogRepository,
    private val media: ExerciseMedia,
    profileRepository: ProfileRepository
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
        viewModelScope.launch {
            profileRepository.profile.collect { profile ->
                _uiState.update { it.copy(goal = profile?.trainingGoal, experience = profile?.experience) }
            }
        }
    }

    fun thumbnail(exercise: Exercise): String? = media.thumbnail(exercise)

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
    val bodyPart: BodyPart? = null,
    val schemes: List<RepScheme> = emptyList(),
    val selectedSchemeId: String? = null,
    val userGoal: TrainingGoal = TrainingGoal.DEFAULT,
    val sets: Int = 3,
    val reps: Int = 10,
    val activeWorkoutId: String? = null,
    val isStarting: Boolean = false,
    val openWorkoutId: String? = null,
    val isLoading: Boolean = true,
    val error: String? = null
) {
    val selectedScheme: RepScheme? get() = schemes.firstOrNull { it.id == selectedSchemeId }
}

@HiltViewModel
class ExerciseDetailViewModel @Inject constructor(
    savedStateHandle: androidx.lifecycle.SavedStateHandle,
    exerciseRepository: ExerciseRepository,
    private val workoutRepository: WorkoutRepository,
    private val media: ExerciseMedia,
    profileRepository: ProfileRepository
) : ViewModel() {
    private val slug: String = checkNotNull(savedStateHandle["slug"])
    private val _uiState = MutableStateFlow(ExerciseDetailUiState())
    val uiState: StateFlow<ExerciseDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(exerciseRepository.exercise(slug), profileRepository.profile) { exercise, profile ->
                exercise to profile
            }.collect { (exercise, profile) ->
                val schemes = exercise?.let { RepSchemes.forExercise(it, profile?.experience) }.orEmpty()
                val goal = profile?.trainingGoal ?: TrainingGoal.DEFAULT
                _uiState.update { current ->
                    val keep = current.selectedSchemeId != null && schemes.any { it.id == current.selectedSchemeId }
                    // Open on the plan that matches the user's goal.
                    val first = schemes.firstOrNull { it.goal == goal } ?: schemes.firstOrNull()
                    current.copy(
                        exercise = exercise,
                        frameSources = exercise?.let(media::frames).orEmpty(),
                        bodyPart = exercise?.let { e -> BodyPart.entries.firstOrNull { e in it } },
                        schemes = schemes,
                        userGoal = goal,
                        selectedSchemeId = if (keep) current.selectedSchemeId else first?.id,
                        sets = if (keep) current.sets else first?.sets ?: 3,
                        reps = if (keep) current.reps else first?.targetReps ?: 10,
                        isLoading = false
                    )
                }
            }
        }
        viewModelScope.launch {
            workoutRepository.activeWorkoutId.collect { id ->
                _uiState.update { it.copy(activeWorkoutId = id) }
            }
        }
    }

    fun selectScheme(id: String) {
        val scheme = _uiState.value.schemes.firstOrNull { it.id == id } ?: return
        _uiState.update { it.copy(selectedSchemeId = id, sets = scheme.sets, reps = scheme.targetReps) }
    }

    fun updateSets(value: Int) = _uiState.update { it.copy(sets = value.coerceIn(1, 20)) }

    fun updateReps(value: Int) = _uiState.update { it.copy(reps = value.coerceIn(1, 999)) }

    fun consumeOpenWorkout() = _uiState.update { it.copy(openWorkoutId = null) }

    /** Adds this exercise to the current workout, or starts a new one with it. */
    fun startWithExercise() {
        val state = _uiState.value
        if (state.isStarting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isStarting = true, error = null) }
            try {
                val id = workoutRepository.addExerciseToActiveWorkout(slug, state.sets, state.reps)
                _uiState.update { it.copy(isStarting = false, openWorkoutId = id) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ExerciseDetailViewModel", "Could not start the workout.", exception)
                _uiState.update {
                    it.copy(isStarting = false, error = exception.message ?: "Could not start the workout.")
                }
            }
        }
    }
}
