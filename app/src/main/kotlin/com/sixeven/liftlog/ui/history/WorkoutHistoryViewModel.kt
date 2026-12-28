package com.sixeven.liftlog.ui.history

import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.model.WorkoutSession
import com.sixeven.liftlog.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    val isLoading: Boolean = true,
    val deleteComplete: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class PastWorkoutViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: WorkoutRepository
) : ViewModel() {
    private val workoutId: String = checkNotNull(savedStateHandle["workoutId"])
    private val _uiState = MutableStateFlow(PastWorkoutUiState())
    val uiState: StateFlow<PastWorkoutUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeWorkout(workoutId).collect { session ->
                _uiState.update {
                    it.copy(
                        session = session,
                        notes = if (it.isLoading) session?.workout?.notes.orEmpty() else it.notes,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun updateNotes(value: String) = _uiState.update { it.copy(notes = value) }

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
                repository.deleteWorkout(workoutId)
                _uiState.update { it.copy(deleteComplete = true, error = null) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("PastWorkoutViewModel", "Could not delete workout.", exception)
                _uiState.update { it.copy(error = "Could not delete workout.") }
            }
        }
    }
}
