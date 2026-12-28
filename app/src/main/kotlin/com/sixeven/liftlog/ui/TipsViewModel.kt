package com.sixeven.liftlog.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.local.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** Persists which first-run tip tours have been shown. */
@HiltViewModel
class TipsViewModel @Inject constructor(
    private val userSettings: UserSettings
) : ViewModel() {
    val seenTours: Flow<Set<String>> = userSettings.seenTours

    fun markSeen(id: String) {
        viewModelScope.launch { userSettings.markTourSeen(id) }
    }

    fun resetAll() {
        viewModelScope.launch { userSettings.resetTours() }
    }
}
