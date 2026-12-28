package com.sixeven.liftlog.domain.strength

import com.sixeven.liftlog.data.model.PreviousSet
import com.sixeven.liftlog.data.model.SetType
import com.sixeven.liftlog.data.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StrengthTest {
    private fun sets(vararg pairs: Pair<Double, Int>) =
        pairs.mapIndexed { i, (w, r) -> PreviousSet(i + 1, w, r, SetType.WORKING, true) }

    @Test
    fun estimatedMaxUsesEpleyUpToTwelveReps() {
        assertEquals(80.0, checkNotNull(StrengthMath.estimatedOneRepMax(60.0, 10)), 0.001)
        assertEquals(100.0, checkNotNull(StrengthMath.estimatedOneRepMax(100.0, 1)), 0.001)
        assertNull(StrengthMath.estimatedOneRepMax(60.0, 15))
        assertNull(StrengthMath.estimatedOneRepMax(0.0, 5))
    }

    @Test
    fun repMaxesCountHeavierSetsForLowerReps() {
        val best = StrengthMath.repMaxes(listOf(60.0 to 8, 70.0 to 3, 50.0 to 12))
        assertEquals(70.0, best[1])
        assertEquals(70.0, best[3])
        assertEquals(60.0, best[5])
        assertEquals(60.0, best[8])
        assertEquals(50.0, best[12])
        assertEquals(mapOf(3 to 70.0, 8 to 60.0, 12 to 50.0), StrengthMath.distinctRepMaxes(best))
    }

    @Test
    fun addsWeightWhenEverySetHitsTarget() {
        val upper = ProgressionAdvisor.suggest(sets(60.0 to 8, 60.0 to 8, 60.0 to 9), 8, "weight_reps", false, WeightUnit.KG)
        assertEquals(SuggestionKind.ADD_WEIGHT, upper?.kind)
        assertEquals(62.5, upper?.weight)
        val lower = ProgressionAdvisor.suggest(sets(100.0 to 5, 100.0 to 5), 5, "weight_reps", true, WeightUnit.KG)
        assertEquals(105.0, lower?.weight)
    }

    @Test
    fun repeatsWeightWhenASetFellShort() {
        val s = ProgressionAdvisor.suggest(sets(60.0 to 8, 60.0 to 6), 8, "weight_reps", false, WeightUnit.KG)
        assertEquals(SuggestionKind.REPEAT, s?.kind)
        assertEquals(60.0, s?.weight)
    }

    @Test
    fun poundsUsePoundSteps() {
        val kg = 135.0 / KG_TO_LB
        val s = ProgressionAdvisor.suggest(sets(kg to 10, kg to 10), 10, "weight_reps", false, WeightUnit.LB)
        assertEquals(140.0, s?.weight)
    }

    @Test
    fun bodyweightAddsReps() {
        val s = ProgressionAdvisor.suggest(sets(0.0 to 12, 0.0 to 10), 12, "bodyweight_reps", false, WeightUnit.KG)
        assertEquals(SuggestionKind.ADD_REPS, s?.kind)
        assertNull(s?.weight)
        assertEquals(11, s?.reps)
    }

    @Test
    fun skipsTimedWorkAndWarmUps() {
        assertNull(ProgressionAdvisor.suggest(sets(0.0 to 40), 40, "duration", false, WeightUnit.KG))
        val warmups = listOf(PreviousSet(1, 40.0, 10, SetType.WARMUP, true))
        assertNull(ProgressionAdvisor.suggest(warmups, 8, "weight_reps", false, WeightUnit.KG))
    }
}
