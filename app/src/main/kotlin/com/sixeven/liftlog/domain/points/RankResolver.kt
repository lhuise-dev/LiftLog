package com.sixeven.liftlog.domain.points

import com.sixeven.liftlog.data.model.RankTier
import com.sixeven.liftlog.data.model.RankTierDefaults

data class RankedTier(
    val tier: RankTier,
    val isUnlocked: Boolean,
    val isCurrent: Boolean
)

data class RankProgress(
    val totalPoints: Int,
    val currentTier: RankTier,
    val nextTier: RankTier?,
    val pointsIntoCurrentTier: Int,
    val pointsToNextTier: Int,
    val fractionToNextTier: Float,
    val ladder: List<RankedTier>
)

object RankResolver {
    fun resolve(points: Int, availableTiers: List<RankTier>): RankProgress {
        val totalPoints = points.coerceAtLeast(0)
        val tiers = (availableTiers.ifEmpty { RankTierDefaults.all })
            .distinctBy { it.id }
            .sortedWith(compareBy<RankTier> { it.minPoints }.thenBy { it.sortOrder })
        val currentIndex = tiers.indexOfLast { it.minPoints <= totalPoints }
            .coerceAtLeast(0)
        val currentTier = tiers[currentIndex]
        val nextTier = tiers.getOrNull(currentIndex + 1)
        val pointsIntoCurrentTier = (totalPoints - currentTier.minPoints).coerceAtLeast(0)
        val pointsToNextTier = nextTier?.let { it.minPoints - currentTier.minPoints } ?: 0
        val fraction = if (nextTier == null || pointsToNextTier <= 0) {
            1f
        } else {
            (pointsIntoCurrentTier.toFloat() / pointsToNextTier).coerceIn(0f, 1f)
        }

        return RankProgress(
            totalPoints = totalPoints,
            currentTier = currentTier,
            nextTier = nextTier,
            pointsIntoCurrentTier = pointsIntoCurrentTier,
            pointsToNextTier = pointsToNextTier,
            fractionToNextTier = fraction,
            ladder = tiers.mapIndexed { index, tier ->
                RankedTier(
                    tier = tier,
                    isUnlocked = index <= currentIndex,
                    isCurrent = index == currentIndex
                )
            }
        )
    }
}
