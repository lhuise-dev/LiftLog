package com.sixeven.liftlog.domain.points

import com.sixeven.liftlog.data.model.RankTierDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RankResolverTest {
    @Test
    fun resolvesCurrentAndNextTierProgress() {
        val progress = RankResolver.resolve(1_000, RankTierDefaults.all)

        assertEquals("iron", progress.currentTier.id)
        assertEquals("bronze", progress.nextTier?.id)
        assertEquals(500, progress.pointsIntoCurrentTier)
        assertEquals(1_000, progress.pointsToNextTier)
        assertEquals(0.5f, progress.fractionToNextTier, 0.001f)
    }

    @Test
    fun unlocksTiersAtTheirExactThreshold() {
        val progress = RankResolver.resolve(1_500, RankTierDefaults.all)

        assertEquals("bronze", progress.currentTier.id)
        assertTrue(progress.ladder.first { it.tier.id == "bronze" }.isCurrent)
        assertTrue(progress.ladder.first { it.tier.id == "bronze" }.isUnlocked)
        assertFalse(progress.ladder.first { it.tier.id == "silver" }.isUnlocked)
    }

    @Test
    fun lastTierHasNoNextTierAndClampsNegativePoints() {
        val negative = RankResolver.resolve(-5, RankTierDefaults.all)
        val highest = RankResolver.resolve(Int.MAX_VALUE, RankTierDefaults.all)

        assertEquals(0, negative.totalPoints)
        assertEquals("rookie", negative.currentTier.id)
        assertEquals("titan", highest.currentTier.id)
        assertNull(highest.nextTier)
        assertEquals(1f, highest.fractionToNextTier, 0f)
    }
}
