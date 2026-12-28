package com.sixeven.liftlog.domain.body

import com.sixeven.liftlog.data.model.WeightUnit
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BodyMetricsTest {
    @Test
    fun bmiUsesAsianCutOffs() {
        val bmi = checkNotNull(BodyMetrics.bmi(70.0, 175.0))
        assertEquals(22.86, bmi, 0.01)
        assertEquals(BmiCategory.HEALTHY, BmiCategory.of(bmi))
        assertEquals(BmiCategory.UNDERWEIGHT, BmiCategory.of(18.4))
        assertEquals(BmiCategory.OVERWEIGHT, BmiCategory.of(23.0))
        assertEquals(BmiCategory.OVERWEIGHT, BmiCategory.of(25.1))
        assertEquals(BmiCategory.OBESE, BmiCategory.of(27.5))
        assertNull(BodyMetrics.bmi(70.0, 0.0))
    }

    @Test
    fun healthyRangeMatchesHealthyBand() {
        val range = BodyMetrics.healthyWeightRange(170.0)
        assertEquals(53.5, range.start, 0.1)
        assertEquals(66.4, range.endInclusive, 0.1)
    }

    @Test
    fun waistToHeightRisk() {
        assertEquals(WaistRisk.HEALTHY, BodyMetrics.waistRisk(checkNotNull(BodyMetrics.waistToHeight(80.0, 175.0))))
        assertEquals(WaistRisk.RAISED, BodyMetrics.waistRisk(0.55))
        assertEquals(WaistRisk.HIGH, BodyMetrics.waistRisk(0.6))
    }

    @Test
    fun trendDampsOneHeavyDay() {
        val start = LocalDate.of(2026, 12, 1)
        val points = BodyMetrics.trend(
            listOf(start to 70.0, start.plusDays(1) to 70.0, start.plusDays(2) to 72.0)
        )
        assertEquals(70.0, points[1].trendKg, 0.001)
        // A 2 kg jump moves the trend only 0.2 kg.
        assertEquals(70.2, points[2].trendKg, 0.001)
    }

    @Test
    fun goalProgressHandlesGainAndLoss() {
        assertEquals(0.5f, BodyMetrics.goalProgress(60.0, 62.5, 65.0), 0.001f)
        assertEquals(0.5f, BodyMetrics.goalProgress(80.0, 75.0, 70.0), 0.001f)
        assertEquals(0f, BodyMetrics.goalProgress(80.0, 82.0, 70.0), 0.001f)
    }

    @Test
    fun bodyInputValidatesAndConverts() {
        val ok = BodyInput.parse("170", "150", "140", "28", WeightUnit.LB, LocalDate.of(2026, 1, 1))
        assertNull(ok.error)
        assertEquals(68.0, checkNotNull(ok.weightKg), 0.1)
        assertEquals(1998, ok.birthYear)
        val blank = BodyInput.parse("", "", "", "", WeightUnit.KG)
        assertNull(blank.error)
        assertNull(blank.heightCm)
        assertNotNull(BodyInput.parse("17", "", "", "", WeightUnit.KG).error)
        assertNotNull(BodyInput.parse("", "", "", "4", WeightUnit.KG, LocalDate.of(2026, 1, 1)).error)
        assertEquals("28", BodyInput.ageText(1998, LocalDate.of(2026, 1, 1)))
    }

    @Test
    fun measurementsConvertFeetAndCatchBadWaists() {
        val cm = BodyInput.cmFromFeet("5", "7")!!
        assertEquals(170.2, cm, 0.05)
        assertEquals(5 to 7, BodyInput.toFeet(cm))
        assertNull(BodyInput.cmFromFeet("", ""))
        val ok = BodyInput.parseMeasurements("170", "72", "32", WeightUnit.KG, imperialLengths = true)
        assertNull(ok.error)
        assertEquals(81.28, ok.waistCm!!, 0.01)
        // A 44 cm waist (likely a typo) is refused, and ignored in the ratio.
        assertNotNull(BodyInput.parseMeasurements("170", "72", "44", WeightUnit.KG, imperialLengths = false).error)
        assertNull(BodyMetrics.waistToHeight(44.0, 170.0))
        assertNotNull(BodyInput.parseMeasurements("170", "", "80", WeightUnit.KG, imperialLengths = false).error)
        assertTrue(BodyInput.feetAndInches(170.0) == "5 ft 7 in")
    }
}
