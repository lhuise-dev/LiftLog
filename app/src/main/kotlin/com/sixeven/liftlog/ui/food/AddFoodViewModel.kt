package com.sixeven.liftlog.ui.food

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.repository.FoodRepository
import com.sixeven.liftlog.domain.food.FoodCatalog
import com.sixeven.liftlog.domain.food.FoodItem
import com.sixeven.liftlog.domain.food.Meal
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OnlineStatus { IDLE, LOADING, DONE, FAILED }

data class AddFoodUiState(
    val meal: Meal = Meal.SNACKS,
    val day: LocalDate = LocalDate.now(),
    val query: String = "",
    val recent: List<FoodItem> = emptyList(),
    val local: List<FoodItem> = FoodCatalog.foods,
    val online: List<FoodItem> = emptyList(),
    val onlineStatus: OnlineStatus = OnlineStatus.IDLE,
    /** A food picked or scanned, waiting for its serving size. */
    val selected: FoodItem? = null,
    val message: String? = null,
    val added: Boolean = false
)

@HiltViewModel
class AddFoodViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: FoodRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        AddFoodUiState(
            meal = Meal.fromName(savedStateHandle.get<String>("meal")),
            day = savedStateHandle.get<String>("day")?.toLongOrNull()?.let(LocalDate::ofEpochDay) ?: LocalDate.now()
        )
    )
    val uiState: StateFlow<AddFoodUiState> = _uiState.asStateFlow()
    private var onlineJob: Job? = null

    init {
        viewModelScope.launch {
            repository.recentFoods.collect { recent -> _uiState.update { it.copy(recent = recent) } }
        }
    }

    fun updateQuery(query: String) {
        onlineJob?.cancel()
        _uiState.update {
            it.copy(query = query, local = FoodCatalog.search(query), online = emptyList(), onlineStatus = OnlineStatus.IDLE)
        }
    }

    /** Recent foods matching the query, so past entries are found first. */
    fun matchingRecent(state: AddFoodUiState): List<FoodItem> {
        val words = state.query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return state.recent
        return state.recent.filter { food ->
            val text = (food.name + " " + food.brand.orEmpty()).lowercase()
            words.all { it in text }
        }
    }

    fun searchOnline() {
        val query = _uiState.value.query.trim()
        if (query.length < 2) return
        onlineJob?.cancel()
        onlineJob = viewModelScope.launch {
            _uiState.update { it.copy(onlineStatus = OnlineStatus.LOADING) }
            try {
                val results = repository.searchOnline(query)
                _uiState.update { it.copy(online = results, onlineStatus = OnlineStatus.DONE) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(onlineStatus = OnlineStatus.FAILED) }
            }
        }
    }

    fun onBarcode(code: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(message = "Looking up barcode…") }
            try {
                val food = repository.lookupBarcode(code)
                _uiState.update {
                    if (food == null) {
                        it.copy(message = "That product isn't in Open Food Facts yet. Use Quick add instead.")
                    } else {
                        it.copy(selected = food, message = null)
                    }
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(message = "Couldn't look up the barcode. Check your internet connection.") }
            }
        }
    }

    fun select(food: FoodItem?) = _uiState.update { it.copy(selected = food) }

    fun add(food: FoodItem, servings: Double, meal: Meal) {
        viewModelScope.launch {
            try {
                repository.log(food, servings, meal, _uiState.value.day)
                _uiState.update { it.copy(selected = null, added = true) }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update { it.copy(message = exception.message ?: "Couldn't add that food.") }
            }
        }
    }

    fun showMessage(message: String) = _uiState.update { it.copy(message = message) }

    fun consumeMessage() = _uiState.update { it.copy(message = null) }
}
