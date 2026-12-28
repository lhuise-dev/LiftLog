package com.sixeven.liftlog.ui.workout

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.AvatarPreset
import com.sixeven.liftlog.data.model.Exercise
import com.sixeven.liftlog.data.model.Profile
import com.sixeven.liftlog.data.model.Routine
import com.sixeven.liftlog.data.model.WorkoutSession
import com.sixeven.liftlog.data.repository.AvatarRepository
import com.sixeven.liftlog.data.repository.CatalogRepository
import com.sixeven.liftlog.data.repository.ExerciseMedia
import com.sixeven.liftlog.data.repository.ExerciseRepository
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.data.repository.ProgressRepository
import com.sixeven.liftlog.data.repository.RoutineRepository
import com.sixeven.liftlog.data.repository.WorkoutRepository
import com.sixeven.liftlog.domain.catalog.BodyPart
import com.sixeven.liftlog.domain.points.RankProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BodyPartCard(
    val part: BodyPart,
    val exerciseCount: Int,
    val coverImage: String?
)

private data class WorkoutHomeInputs(
    val profile: Profile?,
    val routines: List<Routine>,
    val activeWorkoutId: String?,
    val rankProgress: RankProgress
)

data class WorkoutHomeUiState(
    val profile: Profile? = null,
    val avatarPresets: List<AvatarPreset> = emptyList(),
    val avatarImageSource: String? = null,
    val routines: List<Routine> = emptyList(),
    val rankProgress: RankProgress? = null,
    val activeWorkoutId: String? = null,
    val pendingWorkoutId: String? = null,
    val bodyParts: List<BodyPartCard> = BodyPart.entries.map { BodyPartCard(it, 0, null) },
    val totalExercises: Int = 0,
    val weekWorkouts: Int = 0,
    val catalogLoading: Boolean = false,
    val catalogError: String? = null,
    val isLoading: Boolean = true,
    val error: String? = null
)

@HiltViewModel
class WorkoutHomeViewModel @Inject constructor(
    profileRepository: ProfileRepository,
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository,
    avatarRepository: AvatarRepository,
    progressRepository: ProgressRepository,
    exerciseRepository: ExerciseRepository,
    private val catalogRepository: CatalogRepository,
    private val media: ExerciseMedia
) : ViewModel() {
    private val _uiState = MutableStateFlow(WorkoutHomeUiState())
    val uiState: StateFlow<WorkoutHomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                profileRepository.profile,
                routineRepository.routines,
                workoutRepository.activeWorkoutId,
                progressRepository.rankProgress
            ) { profile, routines, activeWorkoutId, rankProgress ->
                WorkoutHomeInputs(profile, routines, activeWorkoutId, rankProgress)
            }.collect { (profile, routines, activeWorkoutId, rankProgress) ->
                _uiState.update {
                    it.copy(
                        profile = profile,
                        avatarImageSource = it.avatarPresets.firstOrNull { preset ->
                            preset.id == profile?.avatarId
                        }?.imageSource,
                        routines = routines,
                        activeWorkoutId = activeWorkoutId,
                        rankProgress = rankProgress,
                        isLoading = false
                    )
                }
            }
        }
        // Collected separately: the flow above never completes, so anything
        // launched after its collect() would never run.
        viewModelScope.launch {
            avatarRepository.presets.collect { presets ->
                _uiState.update { state ->
                    state.copy(
                        avatarPresets = presets,
                        avatarImageSource = presets.firstOrNull {
                            it.id == state.profile?.avatarId
                        }?.imageSource
                    )
                }
            }
        }
        viewModelScope.launch {
            exerciseRepository.exercises.collect { exercises -> applyExercises(exercises) }
        }
        viewModelScope.launch {
            workoutRepository.history.collect { history ->
                _uiState.update { it.copy(weekWorkouts = countThisWeek(history)) }
            }
        }
        loadCatalog(force = false)
    }

    fun retryCatalog() = loadCatalog(force = true)

    fun startEmptyWorkout() = startWorkout()

    fun startRoutine(id: String) = startWorkout(id)

    fun consumePendingWorkout() {
        _uiState.update { it.copy(pendingWorkoutId = null) }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch {
            try {
                routineRepository.deleteRoutine(id)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("WorkoutHomeViewModel", "Could not delete routine.", exception)
                _uiState.update { it.copy(error = "Could not delete the routine.") }
            }
        }
    }

    private fun loadCatalog(force: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(catalogLoading = true, catalogError = null) }
            try {
                if (force) catalogRepository.refresh() else catalogRepository.refreshIfCatalogEmpty()
                _uiState.update { it.copy(catalogLoading = false) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("WorkoutHomeViewModel", "Could not load the exercise catalog.", exception)
                _uiState.update {
                    it.copy(
                        catalogLoading = false,
                        catalogError = "Connect to the internet once to download the exercise library."
                    )
                }
            }
        }
    }

    private fun applyExercises(exercises: List<Exercise>) {
        val cards = BodyPart.entries.map { part ->
            BodyPartCard(
                part = part,
                exerciseCount = exercises.count { it in part },
                coverImage = part.coverExercise(exercises)?.let(media::thumbnail)
            )
        }
        _uiState.update { it.copy(bodyParts = cards, totalExercises = exercises.size) }
    }

    private fun countThisWeek(history: List<WorkoutSession>): Int {
        val zone = ZoneId.systemDefault()
        val weekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return history.count { session ->
            val ended = session.workout.endedAt ?: return@count false
            session.workout.pointsEarned > 0 &&
                !Instant.ofEpochMilli(ended).atZone(zone).toLocalDate().isBefore(weekStart)
        }
    }

    private fun startWorkout(routineId: String? = null) {
        viewModelScope.launch {
            try {
                val id = workoutRepository.startWorkout(routineId)
                _uiState.update { it.copy(pendingWorkoutId = id, error = null) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("WorkoutHomeViewModel", "Could not start workout.", exception)
                _uiState.update { it.copy(error = exception.message ?: "Could not start workout.") }
            }
        }
    }
}

data class RoutineExerciseDraft(
    val exerciseSlug: String,
    val exerciseName: String,
    val targetSets: Int = 3,
    val targetReps: Int = 10
)

data class RoutineEditorUiState(
    val id: String? = null,
    val name: String = "",
    val notes: String = "",
    val exercises: List<RoutineExerciseDraft> = emptyList(),
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class RoutineEditorViewModel @Inject constructor(
    savedStateHandle: androidx.lifecycle.SavedStateHandle,
    private val routineRepository: RoutineRepository,
    private val exerciseRepository: com.sixeven.liftlog.data.repository.ExerciseRepository
) : ViewModel() {
    private val routineId: String? =
        savedStateHandle.get<String>("routineId")?.takeUnless { it == "new" }
    private val _uiState = MutableStateFlow(RoutineEditorUiState(id = routineId))
    val uiState: StateFlow<RoutineEditorUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (routineId != null) {
                val routine = routineRepository.getRoutine(routineId)
                if (routine == null) {
                    _uiState.update {
                        it.copy(isLoading = false, error = "This routine could not be found.")
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            name = routine.name,
                            notes = routine.notes,
                            exercises = routine.exercises.map { exercise ->
                                RoutineExerciseDraft(
                                    exerciseSlug = exercise.exerciseSlug,
                                    exerciseName = exercise.exerciseName,
                                    targetSets = exercise.targetSets,
                                    targetReps = exercise.targetReps
                                )
                            },
                            isLoading = false
                        )
                    }
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun updateName(value: String) = _uiState.update { it.copy(name = value, error = null) }

    fun updateNotes(value: String) = _uiState.update { it.copy(notes = value) }

    fun addExercise(slug: String) {
        viewModelScope.launch {
            val exercise = exerciseRepository.exercise(slug).firstOrNull() ?: return@launch
            _uiState.update { current ->
                if (current.exercises.any { it.exerciseSlug == slug }) {
                    current.copy(error = "That exercise is already in this routine.")
                } else {
                    current.copy(
                        exercises = current.exercises + RoutineExerciseDraft(slug, exercise.name),
                        error = null
                    )
                }
            }
        }
    }

    fun updateTargetSets(slug: String, value: String) {
        val number = value.filter(Char::isDigit).take(2).toIntOrNull() ?: 1
        if (number !in 1..20) return
        _uiState.update { state ->
            state.copy(exercises = state.exercises.map {
                if (it.exerciseSlug == slug) it.copy(targetSets = number) else it
            })
        }
    }

    fun updateTargetReps(slug: String, value: String) {
        val number = value.filter(Char::isDigit).take(3).toIntOrNull() ?: 1
        if (number !in 1..100) return
        _uiState.update { state ->
            state.copy(exercises = state.exercises.map {
                if (it.exerciseSlug == slug) it.copy(targetReps = number) else it
            })
        }
    }

    fun removeExercise(slug: String) {
        _uiState.update { state ->
            state.copy(exercises = state.exercises.filterNot { it.exerciseSlug == slug })
        }
    }

    fun save() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null) }
            try {
                routineRepository.saveRoutine(
                    id = state.id,
                    name = state.name,
                    notes = state.notes,
                    exercises = state.exercises.mapIndexed { index, exercise ->
                        com.sixeven.liftlog.data.model.RoutineExercise(
                            exerciseSlug = exercise.exerciseSlug,
                            exerciseName = exercise.exerciseName,
                            position = index,
                            targetSets = exercise.targetSets,
                            targetReps = exercise.targetReps
                        )
                    }
                )
                _uiState.update { it.copy(isSaving = false, saved = true) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("RoutineEditorViewModel", "Could not save routine.", exception)
                _uiState.update {
                    it.copy(isSaving = false, error = exception.message ?: "Could not save routine.")
                }
            }
        }
    }
}
