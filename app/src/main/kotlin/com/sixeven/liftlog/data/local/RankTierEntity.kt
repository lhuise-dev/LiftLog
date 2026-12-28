package com.sixeven.liftlog.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sixeven.liftlog.data.model.RankTier

@Entity(tableName = "rank_tiers")
data class RankTierEntity(
    @PrimaryKey val id: String,
    val name: String,
    val minPoints: Int,
    val colorHex: String,
    val iconPath: String?,
    val sortOrder: Int
) {
    fun toModel() = RankTier(
        id = id,
        name = name,
        minPoints = minPoints,
        colorHex = colorHex,
        iconPath = iconPath,
        sortOrder = sortOrder
    )
}
