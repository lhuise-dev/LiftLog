package com.sixeven.liftlog.data.repository

import com.sixeven.liftlog.data.local.AvatarPresetDao
import com.sixeven.liftlog.data.model.AvatarPreset
import com.sixeven.liftlog.data.remote.SupabaseClientProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class AvatarRepository @Inject constructor(
    private val avatarPresetDao: AvatarPresetDao,
    private val supabase: SupabaseClientProvider
) {
    val presets: Flow<List<AvatarPreset>> = avatarPresetDao.observeAll().map { entities ->
        entities.map { entity ->
            entity.toModel(
                entity.imagePath?.let { path ->
                    supabase.publicStorageUrl("avatars", path)
                }
            )
        }
    }
}
