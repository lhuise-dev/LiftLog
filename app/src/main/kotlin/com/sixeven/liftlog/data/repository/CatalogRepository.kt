package com.sixeven.liftlog.data.repository

import androidx.room.withTransaction
import com.sixeven.liftlog.data.local.AvatarPresetDao
import com.sixeven.liftlog.data.local.AvatarPresetEntity
import com.sixeven.liftlog.data.local.ExerciseDao
import com.sixeven.liftlog.data.local.ExerciseEntity
import com.sixeven.liftlog.data.local.LiftLogDatabase
import com.sixeven.liftlog.data.local.RankTierDao
import com.sixeven.liftlog.data.local.RankTierEntity
import com.sixeven.liftlog.data.model.AvatarPresetDefaults
import com.sixeven.liftlog.data.model.RankTierDefaults
import com.sixeven.liftlog.data.remote.AvatarPresetDto
import com.sixeven.liftlog.data.remote.ExerciseDto
import com.sixeven.liftlog.data.remote.RankTierDto
import com.sixeven.liftlog.data.remote.SupabaseClientProvider
import io.github.jan.supabase.postgrest.from
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class CatalogRepository @Inject constructor(
    private val database: LiftLogDatabase,
    private val exerciseDao: ExerciseDao,
    private val avatarPresetDao: AvatarPresetDao,
    private val rankTierDao: RankTierDao,
    private val supabase: SupabaseClientProvider
) {
    private val syncMutex = Mutex()

    suspend fun refreshIfCatalogEmpty() {
        syncMutex.withLock {
            ensureBundledFallbacks()
            if (exerciseDao.catalogCount() == 0) refreshCatalog()
        }
    }

    suspend fun refresh() {
        syncMutex.withLock { refreshCatalog() }
    }

    private suspend fun refreshCatalog() {
        ensureBundledFallbacks()
        val client = supabase.requireClient()
        val exercises = client.from("exercises").select().decodeList<ExerciseDto>()
        if (exercises.isEmpty()) {
            throw IllegalStateException("The exercise catalog is empty.")
        }
        val avatars = client.from("avatar_presets").select().decodeList<AvatarPresetDto>()
        val tiers = client.from("rank_tiers").select().decodeList<RankTierDto>()

        database.withTransaction {
            exerciseDao.deleteCatalog()
            exerciseDao.saveAll(exercises.map { it.toEntity() })
            avatars.forEach { avatar ->
                val bundledAssetId = avatarPresetDao.getById(avatar.id)?.bundledAssetId
                avatarPresetDao.save(avatar.toEntity(bundledAssetId))
            }
            if (tiers.isNotEmpty()) rankTierDao.saveAll(tiers.map { it.toEntity() })
        }
    }

    private suspend fun ensureBundledFallbacks() {
        avatarPresetDao.insertBundled(
            AvatarPresetDefaults.all.mapIndexed { index, preset ->
                AvatarPresetEntity(
                    id = preset.id,
                    name = preset.name,
                    imagePath = null,
                    sortOrder = index,
                    bundledAssetId = preset.id
                )
            }
        )
        if (rankTierDao.count() == 0) {
            rankTierDao.saveAll(
                RankTierDefaults.all.map { tier ->
                    RankTierEntity(
                        id = tier.id,
                        name = tier.name,
                        minPoints = tier.minPoints,
                        colorHex = tier.colorHex,
                        iconPath = tier.iconPath,
                        sortOrder = tier.sortOrder
                    )
                }
            )
        }
    }

    private fun ExerciseDto.toEntity() = ExerciseEntity(
        slug = slug,
        name = name,
        primaryMuscles = primaryMuscles,
        secondaryMuscles = secondaryMuscles,
        equipment = equipment,
        category = category,
        instructions = instructions,
        framePaths = framePaths,
        updatedAt = updatedAt
    )

    private fun AvatarPresetDto.toEntity(bundledAssetId: String?) = AvatarPresetEntity(
        id = id,
        name = name,
        imagePath = imagePath,
        sortOrder = sortOrder,
        bundledAssetId = bundledAssetId
    )

    private fun RankTierDto.toEntity() = RankTierEntity(
        id = id,
        name = name,
        minPoints = minPoints,
        colorHex = colorHex,
        iconPath = iconPath,
        sortOrder = sortOrder
    )
}
