package com.sixeven.liftlog.ui.history

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.data.model.WorkoutSession
import com.sixeven.liftlog.data.model.PersonalRecord
import com.sixeven.liftlog.data.model.PointsLedgerEntry
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.data.repository.ProgressRepository
import com.sixeven.liftlog.data.repository.WorkoutRepository
import com.sixeven.liftlog.domain.points.RankProgress
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WorkoutHistoryUiState(
    val workouts: List<WorkoutSession> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class WorkoutHistoryViewModel @Inject constructor(
    repository: WorkoutRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(WorkoutHistoryUiState())
    val uiState: StateFlow<WorkoutHistoryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.history.collect { workouts ->
                _uiState.update { it.copy(workouts = workouts, isLoading = false) }
            }
        }
    }
}

data class PastWorkoutUiState(
    val session: WorkoutSession? = null,
    val notes: String = "",
    val unit: WeightUnit = WeightUnit.KG,
    val setDrafts: Map<String, SetEditDraft> = emptyMap(),
    val workoutAwards: List<PointsLedgerEntry> = emptyList(),
    val workoutRecords: List<PersonalRecord> = emptyList(),
    /** Exercises done for the first time in this workout: their records are a baseline, not a PR. */
    val firstTimeSlugs: Set<String> = emptySet(),
    val rankProgress: RankProgress? = null,
    val savingSetId: String? = null,
    val isLoading: Boolean = true,
    val deleteComplete: Boolean = false,
    val error: String? = null
)

data class SetEditDraft(val weight: String, val reps: String)

@HiltViewModel
class PastWorkoutViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WorkoutRepository,
    private val progressRepository: ProgressRepository,
    profileRepository: ProfileRepository
) : ViewModel() {
    private val workoutId: String = checkNotNull(savedStateHandle["workoutId"])
    private val _uiState = MutableStateFlow(PastWorkoutUiState())
    val uiState: StateFlow<PastWorkoutUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(repository.observeWorkout(workoutId), profileRepository.profile, repository.history) {
                    session, profile, history -> Triple(session, profile, history)
            }.collect { (session, profile, history) ->
                val endedAt = session?.workout?.endedAt ?: Long.MAX_VALUE
                val earlier = history.asSequence()
                    .filter { it.workout.id != workoutId && (it.workout.endedAt ?: Long.MAX_VALUE) < endedAt }
                    .flatMap { it.exercises.asSequence().map { e -> e.exerciseSlug } }
                    .toSet()
                _uiState.update {
                    it.copy(
                        firstTimeSlugs = session?.exercises.orEmpty().map { e -> e.exerciseSlug }.filter { slug -> slug !in earlier }.toSet(),
                        session = session,
                        notes = if (it.isLoading) session?.workout?.notes.orEmpty() else it.notes,
                        unit = profile?.unit ?: WeightUnit.KG,
                        isLoading = false
                    )
                }
            }
        }
        viewModelScope.launch {
            combine(
                progressRepository.pointsLedger,
                progressRepository.personalRecords,
                progressRepository.rankProgress
            ) { ledger, records, rank ->
                Triple(ledger, records, rank)
            }.collect { (ledger, records, rank) ->
                _uiState.update {
                    it.copy(
                        workoutAwards = ledger.filter { award -> award.workoutId == workoutId },
                        workoutRecords = records.filter { record -> record.workoutId == workoutId },
                        rankProgress = rank
                    )
                }
            }
        }
    }

    fun updateNotes(value: String) = _uiState.update { it.copy(notes = value) }

    fun updateSetWeight(setId: String, value: String) {
        updateSetDraft(setId) { draft -> draft.copy(weight = value) }
    }

    fun updateSetReps(setId: String, value: String) {
        updateSetDraft(setId) { draft -> draft.copy(reps = value.filter(Char::isDigit).take(3)) }
    }

    fun saveSet(setId: String) {
        val state = _uiState.value
        val session = state.session ?: return
        val workout = session.workout
        if (workout.endedAt == null) return
        val set = session.exercises.flatMap { it.sets }.firstOrNull { it.id == setId } ?: return
        val draft = state.setDrafts[setId] ?: SetEditDraft(
            weight = displayWeight(set.weightKg, state.unit),
            reps = set.reps.toString()
        )
        val enteredWeight = draft.weight.trim().replace(',', '.').toDoubleOrNull()
        val reps = draft.reps.toIntOrNull()
        if (enteredWeight == null || !enteredWeight.isFinite() || enteredWeight < 0.0) {
            _uiState.update { it.copy(error = "Enter a valid non-negative weight.") }
            return
        }
        if (reps == null || reps < 0) {
            _uiState.update { it.copy(error = "Enter a valid non-negative rep count.") }
            return
        }
        val weightKg = if (state.unit == WeightUnit.LB) enteredWeight / KG_TO_LB else enteredWeight
        viewModelScope.launch {
            _uiState.update { it.copy(savingSetId = setId, error = null) }
            try {
                progressRepository.updatePastSetAndRecalculate(workoutId, setId, weightKg, reps)
                _uiState.update {
                    it.copy(
                        savingSetId = null,
                        setDrafts = it.setDrafts - setId,
                        error = null
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("PastWorkoutViewModel", "Could not update workout set.", exception)
                _uiState.update {
                    it.copy(savingSetId = null, error = exception.message ?: "Could not save set.")
                }
            }
        }
    }

    fun saveNotes() {
        viewModelScope.launch {
            try {
                repository.updateNotes(workoutId, _uiState.value.notes)
                _uiState.update { it.copy(error = null) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("PastWorkoutViewModel", "Could not update workout notes.", exception)
                _uiState.update { it.copy(error = "Could not save workout notes.") }
            }
        }
    }

    fun deleteWorkout() {
        viewModelScope.launch {
            try {
                progressRepository.deleteWorkoutAndRecalculate(workoutId)
                _uiState.update { it.copy(deleteComplete = true, error = null) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("PastWorkoutViewModel", "Could not delete workout.", exception)
                _uiState.update { it.copy(error = "Could not delete workout.") }
            }
        }
    }

    private fun updateSetDraft(setId: String, update: (SetEditDraft) -> SetEditDraft) {
        val state = _uiState.value
        val set = state.session?.exercises?.flatMap { it.sets }?.firstOrNull { it.id == setId }
            ?: return
        _uiState.update { current ->
            val draft = current.setDrafts[setId] ?: SetEditDraft(
                weight = displayWeight(set.weightKg, current.unit),
                reps = set.reps.toString()
            )
            current.copy(setDrafts = current.setDrafts + (setId to update(draft)), error = null)
        }
    }

    private fun displayWeight(weightKg: Double, unit: WeightUnit): String {
        val display = if (unit == WeightUnit.LB) weightKg * KG_TO_LB else weightKg
        return "%.1f".format(java.util.Locale.getDefault(), display)
    }

    private companion object {
        const val KG_TO_LB = 2.2046226218
    }
}
