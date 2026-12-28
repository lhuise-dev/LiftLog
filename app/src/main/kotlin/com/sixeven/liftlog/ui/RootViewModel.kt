package com.sixeven.liftlog.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.repository.CatalogRepository
import com.sixeven.liftlog.data.repository.ProfileRepository
import com.sixeven.liftlog.data.repository.ProgressRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

data class RootUiState(
    val isLoading: Boolean = true,
    val onboardingComplete: Boolean = false
)

@HiltViewModel
class RootViewModel @Inject constructor(
    repository: ProfileRepository,
    catalogRepository: CatalogRepository,
    progressRepository: ProgressRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(RootUiState())
    val uiState: StateFlow<RootUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                progressRepository.ensureInitialized()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("RootViewModel", "Could not initialize local progress.", exception)
            }
        }
        viewModelScope.launch {
            try {
                catalogRepository.refreshIfCatalogEmpty()
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                Log.e("RootViewModel", "Initial content catalog sync failed.", exception)
            }
        }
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
