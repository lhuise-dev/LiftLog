package com.sixeven.liftlog.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ExerciseDto(
    val slug: String,
    val name: String,
    @SerialName("primary_muscles") val primaryMuscles: List<String>,
    @SerialName("secondary_muscles") val secondaryMuscles: List<String>,
    val equipment: String,
    val category: String? = null,
    val instructions: List<String> = emptyList(),
    @SerialName("frame_paths") val framePaths: List<String>,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class AvatarPresetDto(
    val id: String,
    val name: String,
    @SerialName("image_path") val imagePath: String,
    @SerialName("sort_order") val sortOrder: Int
)

@Serializable
data class RankTierDto(
    val id: String,
    val name: String,
    @SerialName("min_points") val minPoints: Int,
    @SerialName("color_hex") val colorHex: String,
    @SerialName("icon_path") val iconPath: String? = null,
    @SerialName("sort_order") val sortOrder: Int
)
