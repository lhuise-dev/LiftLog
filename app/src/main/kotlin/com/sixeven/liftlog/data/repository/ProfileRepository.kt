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

    suspend fun resetAllData() {
        userSettings.clear()
        database.clearAllTables()
    }
}
