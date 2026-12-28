package com.sixeven.liftlog.data.repository

import androidx.room.withTransaction
import com.sixeven.liftlog.data.local.LiftLogDatabase
import com.sixeven.liftlog.data.local.ProfileDao
import com.sixeven.liftlog.data.local.ProfileEntity
import com.sixeven.liftlog.data.local.UserSettings
import com.sixeven.liftlog.data.model.Profile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val database: LiftLogDatabase,
    private val profileDao: ProfileDao,
    private val userSettings: UserSettings
) {
    val profile: Flow<Profile?> = profileDao.observeProfile().map { it?.toModel() }
    val onboardingComplete: Flow<Boolean> = userSettings.onboardingComplete

    suspend fun saveProfile(profile: Profile) {
        database.withTransaction {
            profileDao.saveProfile(ProfileEntity.fromModel(profile))
        }
        userSettings.setOnboardingComplete(true)
    }

    /** Changes part of the saved profile, keeping everything else as it is. */
    suspend fun updateProfile(transform: (Profile) -> Profile) {
        database.withTransaction {
            val current = profileDao.getProfile() ?: return@withTransaction
            profileDao.saveProfile(ProfileEntity.fromModel(transform(current.toModel())))
        }
    }

    /** Whether heights and waists show in feet and inches; null until the user picks. */
    val imperialLengths: Flow<Boolean?> = userSettings.imperialLengths

    suspend fun setImperialLengths(imperial: Boolean) = userSettings.setImperialLengths(imperial)

    /** Light, dark or system theme; dark until the user picks. */
    val themeMode: Flow<com.sixeven.liftlog.ui.theme.ThemeMode> =
        userSettings.themeMode.map { name ->
            name?.let(com.sixeven.liftlog.ui.theme.ThemeMode::fromName) ?: com.sixeven.liftlog.ui.theme.ThemeMode.DARK
        }

    suspend fun setThemeMode(mode: com.sixeven.liftlog.ui.theme.ThemeMode) = userSettings.setThemeMode(mode.name)

    suspend fun resetAllData() {
        userSettings.clear()
        database.clearAllTables()
    }
}
