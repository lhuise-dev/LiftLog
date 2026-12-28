package com.sixeven.liftlog.data.repository

import com.sixeven.liftlog.data.local.AvatarPresetDao
import com.sixeven.liftlog.data.model.AvatarPreset
import com.sixeven.liftlog.data.model.AvatarPresetDefaults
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
    /**
     * Bundled athlete avatars always come first and always use the art and
     * names shipped in the app, so an older remote catalog row can never
     * replace them. Extra remote-only presets are appended after them.
     */
    val presets: Flow<List<AvatarPreset>> = avatarPresetDao.observeAll().map { entities ->
        val bundledIds = AvatarPresetDefaults.all.map { it.id }.toSet()
        val remoteOnly = entities
            .filter { it.id !in bundledIds }
            .map { entity ->
                entity.toModel(
                    entity.imagePath?.let { path -> supabase.publicStorageUrl("avatars", path) }
                )
            }
        AvatarPresetDefaults.all + remoteOnly
    }
}
