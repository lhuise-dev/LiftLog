package com.sixeven.liftlog.ui.workout

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.PreviousSet
import com.sixeven.liftlog.data.model.Profile
import com.sixeven.liftlog.data.model.SetType
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.data.model.WorkoutSession
import com.sixeven.liftlog.data.notification.RestTimerNotifier
import com.sixeven.liftlog.data.model.LoggedSet
import com.sixeven.liftlog.data.model.WorkoutExerciseSession
import com.sixeven.liftlog.data.repository.ExerciseRepository
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.domain.catalog.BodyPart
import com.sixeven.liftlog.domain.points.PersonalRecordType
import com.sixeven.liftlog.domain.strength.NextSetSuggestion
import com.sixeven.liftlog.domain.strength.ProgressionAdvisor
import com.sixeven.liftlog.domain.strength.StrengthMath
import kotlinx.coroutines.flow.firstOrNull
import com.sixeven.liftlog.data.repository.ProgressRepository
import com.sixeven.liftlog.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ActiveWorkoutUiState(
    val session: WorkoutSession? = null,
    val unit: WeightUnit = WeightUnit.KG,
    val defaultRestSeconds: Int = 90,
    val notes: String = "",
    val weightDrafts: Map<String, String> = emptyMap(),
    val repsDrafts: Map<String, String> = emptyMap(),
    val previousSets: Map<String, List<PreviousSet>> = emptyMap(),
    /** What to try next for each exercise slug, from its last session. */
    val suggestions: Map<String, NextSetSuggestion> = emptyMap(),
    /** Slugs whose suggestion the user applied this session. */
    val appliedSuggestions: Set<String> = emptySet(),
    /** Records from earlier workouts, by exercise slug. */
    val bests: Map<String, ExerciseBest> = emptyMap(),
    val restTimerRemaining: Int? = null,
    val isLoading: Boolean = true,
    val isFinishing: Boolean = false,
    val finishComplete: Boolean = false,
    val rankUpName: String? = null,
    val discardComplete: Boolean = false,
    val error: String? = null,
    /** A short, self-clearing hint, e.g. why a set can't be checked yet. */
    val notice: String? = null
)

/** An exercise's best results before this workout, in kg. */
data class ExerciseBest(val maxWeightKg: Double?, val estimatedMaxKg: Double?)

@HiltViewModel
class ActiveWorkoutViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val workoutRepository: WorkoutRepository,
    private val profileRepository: ProfileRepository,
    private val restTimerNotifier: RestTimerNotifier,
    private val progressRepository: ProgressRepository,
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {
    private val workoutId: String = checkNotNull(savedStateHandle["workoutId"])
    private val _uiState = MutableStateFlow(ActiveWorkoutUiState())
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()
    private val previousLoaded = mutableSetOf<String>()
    private val setUpdateMutex = Mutex()
    private var timerJob: Job? = null
    private var noticeJob: Job? = null

    init {
        viewModelScope.launch {
            profileRepository.profile.collect { profile ->
                if (profile != null) applyProfile(profile)
            }
        }
        viewModelScope.launch {
            progressRepository.personalRecords.collect { records ->
                val bests = records.groupBy { it.exerciseSlug }.mapValues { (_, list) ->
                    ExerciseBest(
                        maxWeightKg = list.firstOrNull { it.type == PersonalRecordType.MAX_WEIGHT }?.value,
                        estimatedMaxKg = list.firstOrNull { it.type == PersonalRecordType.EST_1RM }?.value
                    )
                }
                _uiState.update { it.copy(bests = bests) }
            }
        }
        viewModelScope.launch {
            workoutRepository.observeWorkout(workoutId).collect { session ->
                if (session == null) {
                    _uiState.update { it.copy(isLoading = false, error = "Workout not found.") }
                    return@collect
                }
                val current = _uiState.value
                val weightDrafts = current.weightDrafts.toMutableMap()
                val repsDrafts = current.repsDrafts.toMutableMap()
                session.exercises.flatMap { it.sets }.forEach { set ->
                    weightDrafts.putIfAbsent(set.id, formatWeight(set.weightKg, current.unit))
                    repsDrafts.putIfAbsent(set.id, set.reps.toString())
                }
                _uiState.update {
                    it.copy(
                        session = session,
                        notes = if (it.isLoading) session.workout.notes else it.notes,
                        weightDrafts = weightDrafts,
                        repsDrafts = repsDrafts,
                        isLoading = false
                    )
                }
                session.exercises.filter { previousLoaded.add(it.exerciseSlug) }.forEach { exercise ->
                    val previous = workoutRepository.previousSets(exercise.exerciseSlug, workoutId)
                    val suggestion = suggestionFor(exercise, previous)
                    _uiState.update {
                        it.copy(
                            previousSets = it.previousSets + (exercise.exerciseSlug to previous),
                            suggestions = if (suggestion == null) it.suggestions
                            else it.suggestions + (exercise.exerciseSlug to suggestion)
                        )
                    }
                }
            }
        }
    }

    /**
     * The set that beat an earlier record for heaviest weight or estimated max,
     * if any. First-ever sessions of an exercise never count as records.
     */
    fun recordSetId(exercise: WorkoutExerciseSession): String? {
        val best = _uiState.value.bests[exercise.exerciseSlug] ?: return null
        val top = exercise.sets
            .filter { it.isCompleted && it.setType == SetType.WORKING && it.weightKg > 0 && it.reps > 0 }
            .maxWithOrNull(compareBy<LoggedSet>({ StrengthMath.estimatedOneRepMax(it.weightKg, it.reps) ?: 0.0 }, { it.weightKg }))
            ?: return null
        val estimate = StrengthMath.estimatedOneRepMax(top.weightKg, top.reps)
        val heavier = best.maxWeightKg != null && top.weightKg > best.maxWeightKg + EPSILON
        val stronger = estimate != null && best.estimatedMaxKg != null && estimate > best.estimatedMaxKg + EPSILON
        return if (heavier || stronger) top.id else null
    }

    /** Fills the exercise's open sets with the suggested weight and reps. */
    fun applySuggestion(exercise: WorkoutExerciseSession) {
        val suggestion = _uiState.value.suggestions[exercise.exerciseSlug] ?: return
        val unit = _uiState.value.unit
        exercise.sets.filter { !it.isCompleted && it.setType == SetType.WORKING }.forEach { set ->
            suggestion.weight?.let { updateWeight(set.id, ProgressionAdvisor.formatWeight(it, unit).substringBefore(' ')) }
            updateReps(set.id, suggestion.reps.toString())
        }
        _uiState.update { it.copy(appliedSuggestions = it.appliedSuggestions + exercise.exerciseSlug) }
    }

    private suspend fun suggestionFor(exercise: WorkoutExerciseSession, previous: List<PreviousSet>): NextSetSuggestion? {
        if (previous.isEmpty()) return null
        val catalog = exerciseRepository.exercise(exercise.exerciseSlug).firstOrNull()
        val planned = exercise.sets.filter { it.setType == SetType.WORKING }.maxOfOrNull { it.reps }
        val target = planned?.takeIf { it > 0 } ?: previous.maxOf { it.reps }
        val lowerBody = catalog != null && (catalog in BodyPart.LEGS || catalog in BodyPart.GLUTES)
        val unit = profileRepository.profile.firstOrNull()?.unit ?: _uiState.value.unit
        return ProgressionAdvisor.suggest(previous, target, catalog?.category, lowerBody, unit)
    }

    fun updateNotes(value: String) {
        _uiState.update { it.copy(notes = value) }
    }

    fun formatWeightForDisplay(weightKg: Double): String =
        formatWeight(weightKg, _uiState.value.unit)

    fun updateWeight(setId: String, value: String) {
        _uiState.update { it.copy(weightDrafts = it.weightDrafts + (setId to value)) }
        val displayWeight = value.toDoubleOrNull() ?: return
        if (!displayWeight.isFinite() || displayWeight < 0) return
        val weightKg = if (_uiState.value.unit == WeightUnit.LB) {
            displayWeight / KG_TO_LB
        } else {
            displayWeight
        }
        viewModelScope.launch {
            try {
                setUpdateMutex.withLock {
                    workoutRepository.updateSetWeight(setId, weightKg)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ActiveWorkoutViewModel", "Could not save the set weight.", exception)
                _uiState.update { it.copy(error = "Could not save set weight.") }
            }
        }
    }

    fun updateReps(setId: String, value: String) {
        _uiState.update { it.copy(repsDrafts = it.repsDrafts + (setId to value)) }
        val reps = value.toIntOrNull() ?: return
        if (reps < 0) return
        viewModelScope.launch {
            try {
                setUpdateMutex.withLock {
                    workoutRepository.updateSetReps(setId, reps)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ActiveWorkoutViewModel", "Could not save the set reps.", exception)
                _uiState.update { it.copy(error = "Could not save reps.") }
            }
        }
    }

    fun updateSetType(setId: String, type: SetType) {
        viewModelScope.launch {
            try {
                workoutRepository.updateSetType(setId, type)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ActiveWorkoutViewModel", "Could not change set type.", exception)
                _uiState.update { it.copy(error = "Could not update set type.") }
            }
        }
    }

    fun completeSet(setId: String, completed: Boolean) {
        val state = _uiState.value
        if (completed && state.restTimerRemaining != null) {
            showNotice("You're resting. End the rest timer to log your next set.")
            return
        }
        if (completed) {
            val weight = state.weightDrafts[setId]?.toDoubleOrNull()
            val reps = state.repsDrafts[setId]?.toIntOrNull()
            if (weight == null || weight < 0 || reps == null || reps < 0) {
                _uiState.update { it.copy(error = "Enter a valid weight and rep count first.") }
                return
            }
            val weightKg = if (state.unit == WeightUnit.LB) weight / KG_TO_LB else weight
            // Start resting immediately so a quick second tap is already locked out.
            startRestTimer()
            viewModelScope.launch {
                try {
                    setUpdateMutex.withLock {
                        workoutRepository.updateSetWeight(setId, weightKg)
                        workoutRepository.updateSetReps(setId, reps)
                        workoutRepository.setCompleted(setId, true)
                    }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    Log.e("ActiveWorkoutViewModel", "Could not complete the set.", exception)
                    _uiState.update { it.copy(error = "Could not complete this set.") }
                }
            }
        } else {
            viewModelScope.launch {
                try {
                    workoutRepository.setCompleted(setId, false)
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    Log.e("ActiveWorkoutViewModel", "Could not reopen the set.", exception)
                    _uiState.update { it.copy(error = "Could not update this set.") }
                }
            }
        }
    }

    fun addSet(workoutExerciseId: String) {
        viewModelScope.launch {
            try {
                workoutRepository.addSet(workoutExerciseId)
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ActiveWorkoutViewModel", "Could not add a set.", exception)
                _uiState.update { it.copy(error = "Could not add a set.") }
            }
        }
    }

    fun addExercise(slug: String) {
        viewModelScope.launch {
            try {
                workoutRepository.addExercise(workoutId, slug)
                _uiState.update { it.copy(error = null) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ActiveWorkoutViewModel", "Could not add an exercise.", exception)
                _uiState.update {
                    it.copy(error = exception.message ?: "Could not add this exercise.")
                }
            }
        }
    }

    fun adjustRestTimer(seconds: Int) {
        val remaining = (_uiState.value.restTimerRemaining ?: return) + seconds
        val adjusted = remaining.coerceAtLeast(0)
        _uiState.update { it.copy(restTimerRemaining = adjusted) }
        restTimerNotifier.scheduleFinished(adjusted)
    }

    fun skipRestTimer() {
        timerJob?.cancel()
        timerJob = null
        restTimerNotifier.cancel()
        _uiState.update { it.copy(restTimerRemaining = null) }
    }

    fun finishWorkout() {
        val notes = _uiState.value.notes
        viewModelScope.launch {
            _uiState.update { it.copy(isFinishing = true, error = null) }
            try {
                val result = progressRepository.finishWorkout(workoutId, notes)
                skipRestTimer()
                _uiState.update {
                    it.copy(
                        isFinishing = false,
                        finishComplete = true,
                        rankUpName = if (result.rankAfter.currentTier.id !=
                            result.rankBefore.currentTier.id
                        ) {
                            result.rankAfter.currentTier.name
                        } else {
                            null
                        }
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ActiveWorkoutViewModel", "Could not finish the workout.", exception)
                _uiState.update {
                    it.copy(isFinishing = false, error = "Could not finish this workout.")
                }
            }
        }
    }

    fun discardWorkout() {
        viewModelScope.launch {
            try {
                workoutRepository.deleteWorkout(workoutId)
                skipRestTimer()
                _uiState.update { it.copy(discardComplete = true) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("ActiveWorkoutViewModel", "Could not discard the workout.", exception)
                _uiState.update { it.copy(error = "Could not discard this workout.") }
            }
        }
    }

    private fun applyProfile(profile: Profile) {
        val oldUnit = _uiState.value.unit
        _uiState.update { state ->
            state.copy(
                unit = profile.unit,
                defaultRestSeconds = profile.defaultRestSeconds,
                weightDrafts = if (oldUnit == profile.unit) state.weightDrafts else {
                    state.session?.exercises.orEmpty().flatMap { it.sets }.associate { set ->
                        set.id to formatWeight(set.weightKg, profile.unit)
                    }
                }
            )
        }
    }

    private fun showNotice(message: String) {
        noticeJob?.cancel()
        _uiState.update { it.copy(notice = message) }
        noticeJob = viewModelScope.launch {
            delay(3_000)
            _uiState.update { it.copy(notice = null) }
        }
    }

    private fun startRestTimer() {
        timerJob?.cancel()
        var remaining = _uiState.value.defaultRestSeconds
        _uiState.update { it.copy(restTimerRemaining = remaining) }
        restTimerNotifier.scheduleFinished(remaining)
        timerJob = viewModelScope.launch {
            while (true) {
                val current = _uiState.value.restTimerRemaining ?: break
                if (current <= 0) break
                delay(1_000)
                _uiState.update { state ->
                    val currentRemaining = state.restTimerRemaining
                    if (currentRemaining == null) state
                    else state.copy(restTimerRemaining = (currentRemaining - 1).coerceAtLeast(0))
                }
            }
            _uiState.update {
                if (it.restTimerRemaining == 0) it.copy(restTimerRemaining = null) else it
            }
            timerJob = null
        }
    }

    private fun formatWeight(weightKg: Double, unit: WeightUnit): String {
        val displayWeight = if (unit == WeightUnit.LB) weightKg * KG_TO_LB else weightKg
        return if (displayWeight == displayWeight.toLong().toDouble()) {
            displayWeight.toLong().toString()
        } else {
            displayWeight.toString()
        }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val KG_TO_LB = 2.2046226218
        const val EPSILON = 0.001
    }
}
