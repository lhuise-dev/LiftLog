package com.sixeven.liftlog.data.model

data class Exercise(
    val slug: String,
    val name: String,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val equipment: String,
    val category: String?,
    val instructions: List<String>,
    val framePaths: List<String>,
    val isCustom: Boolean,
    val customMuscle: String?,
    val customEquipment: String?,
    val updatedAt: String?
)

data class RankTier(
    val id: String,
    val name: String,
    val minPoints: Int,
    val colorHex: String,
    val iconPath: String?,
    val sortOrder: Int
)

data class AvatarPreset(
    val id: String,
    val name: String,
    val imageSource: String?
)

object AvatarPresetDefaults {
    val all = listOf(
        AvatarPreset("avatar-01", "Cobalt", "file:///android_asset/avatars/avatar-01.svg"),
        AvatarPreset("avatar-02", "Coral", "file:///android_asset/avatars/avatar-02.svg"),
        AvatarPreset("avatar-03", "Mint", "file:///android_asset/avatars/avatar-03.svg"),
        AvatarPreset("avatar-04", "Amber", "file:///android_asset/avatars/avatar-04.svg"),
        AvatarPreset("avatar-05", "Lavender", "file:///android_asset/avatars/avatar-05.svg"),
        AvatarPreset("avatar-06", "Rose", "file:///android_asset/avatars/avatar-06.svg")
    )
}

object RankTierDefaults {
    val all = listOf(
        RankTier("rookie", "Rookie", 0, "#78909C", null, 0),
        RankTier("iron", "Iron", 500, "#757575", null, 1),
        RankTier("bronze", "Bronze", 1_500, "#A97142", null, 2),
        RankTier("silver", "Silver", 3_500, "#9E9E9E", null, 3),
        RankTier("gold", "Gold", 7_000, "#F9A825", null, 4),
        RankTier("platinum", "Platinum", 12_000, "#26A69A", null, 5),
        RankTier("diamond", "Diamond", 20_000, "#42A5F5", null, 6),
        RankTier("titan", "Titan", 32_000, "#AB47BC", null, 7)
    )
}
