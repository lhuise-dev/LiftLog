package com.sixeven.liftlog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

data class RootUiState(
    val isLoading: Boolean = true,
    val onboardingComplete: Boolean = false
)

@HiltViewModel
class RootViewModel @Inject constructor(
    repository: ProfileRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(RootUiState())
    val uiState: StateFlow<RootUiState> = _uiState.asStateFlow()

    init {
        repository.onboardingComplete
            .onEach { complete ->
                _uiState.value = RootUiState(
                    isLoading = false,
                    onboardingComplete = complete
                )
            }
            .launchIn(viewModelScope)
    }
}
