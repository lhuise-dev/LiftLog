package com.sixeven.liftlog.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

private val Context.userSettingsDataStore: DataStore<Preferences> by
    preferencesDataStore(name = "user_settings")

class UserSettings @Inject constructor(@ApplicationContext context: Context) {
    private val dataStore = context.userSettingsDataStore

    val onboardingComplete: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[ONBOARDING_COMPLETE] ?: false
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        dataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETE] = complete
        }
    }

    /** Ids of the first-run tip tours the user has already seen. */
    val seenTours: Flow<Set<String>> = dataStore.data.map { preferences ->
        preferences[SEEN_TOURS] ?: emptySet()
    }

    suspend fun markTourSeen(id: String) {
        dataStore.edit { preferences ->
            preferences[SEEN_TOURS] = (preferences[SEEN_TOURS] ?: emptySet()) + id
        }
    }

    suspend fun resetTours() {
        dataStore.edit { preferences -> preferences.remove(SEEN_TOURS) }
    }

    val imperialLengths: Flow<Boolean?> = dataStore.data.map { preferences -> preferences[IMPERIAL_LENGTHS] }

    suspend fun setImperialLengths(imperial: Boolean) {
        dataStore.edit { preferences -> preferences[IMPERIAL_LENGTHS] = imperial }
    }

    /** "SYSTEM", "LIGHT" or "DARK"; null until the user picks (dark by default). */
    val themeMode: Flow<String?> = dataStore.data.map { preferences -> preferences[THEME_MODE] }

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { preferences -> preferences[THEME_MODE] = mode }
    }

    suspend fun clear() {
        dataStore.edit { preferences -> preferences.clear() }
    }

    private companion object {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val SEEN_TOURS = stringSetPreferencesKey("seen_tours")
        val IMPERIAL_LENGTHS = booleanPreferencesKey("imperial_lengths")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }
}
