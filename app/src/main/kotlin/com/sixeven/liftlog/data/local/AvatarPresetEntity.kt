package com.sixeven.liftlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sixeven.liftlog.data.model.AvatarPreset

@Entity(tableName = "avatar_presets")
data class AvatarPresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val imagePath: String?,
    val sortOrder: Int,
    val bundledAssetId: String?
) {
    fun toModel(publicImageUrl: String?) = AvatarPreset(
        id = id,
        name = name,
        imageSource = bundledAssetId?.let { "file:///android_asset/avatars/$it.svg" }
            ?: publicImageUrl
    )
}
