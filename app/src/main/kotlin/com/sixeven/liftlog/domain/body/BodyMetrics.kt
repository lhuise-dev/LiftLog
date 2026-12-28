package com.sixeven.liftlog.domain.body

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * BMI bands for Asian adults, using the WHO expert consultation's action
 * points (Lancet, 2004): "Overweight" from 23 and "Obese" from 27.5, lower than
 * the international 25 and 30 because health risks rise at a lower BMI.
 */
enum class BmiCategory(val title: String, val lowerBound: Double, val note: String) {
    UNDERWEIGHT("Underweight", 0.0, "Below the healthy range. Eating a bit more may help."),
    HEALTHY("Healthy", 18.5, "In the healthy range for your height."),
    OVERWEIGHT("Overweight", 23.0, "Above the healthy range. Check your waist too: it shows whether it's fat or muscle."),
    OBESE("Obese", 27.5, "Well above the healthy range. Small, steady changes add up.");

    companion object {
        fun of(bmi: Double): BmiCategory = entries.last { bmi >= it.lowerBound }
    }
}

enum class WaistRisk(val title: String) {
    HEALTHY("Healthy"),
    RAISED("Raised"),
    HIGH("High")
}

data class TrendPoint(val date: LocalDate, val weightKg: Double, val trendKg: Double)

object BodyMetrics {
    /** Lowest and highest BMI the scale bar shows. */
    const val SCALE_MIN = 15.0
    const val SCALE_MAX = 35.0
    const val ADULT_AGE = 18

    fun bmi(weightKg: Double, heightCm: Double): Double? {
        if (weightKg <= 0 || heightCm <= 0) return null
        val meters = heightCm / 100.0
        return weightKg / (meters * meters)
    }

    /** Weight range that is "Healthy" for [heightCm]. */
    fun healthyWeightRange(heightCm: Double): ClosedFloatingPointRange<Double> {
        val m2 = (heightCm / 100.0).pow(2)
        return (BmiCategory.HEALTHY.lowerBound * m2)..(BmiCategory.OVERWEIGHT.lowerBound * m2 - 0.1)
    }

    fun waistToHeight(waistCm: Double, heightCm: Double): Double? =
        if (waistCm !in BodyInput.WAIST_RANGE_CM || heightCm <= 0) null else waistCm / heightCm

    /** Under 0.5 is healthy for adults of any height; 0.6 and up is high. */
    fun waistRisk(ratio: Double): WaistRisk = when {
        ratio < 0.5 -> WaistRisk.HEALTHY
        ratio < 0.6 -> WaistRisk.RAISED
        else -> WaistRisk.HIGH
    }

    fun age(birthYear: Int?, today: LocalDate = LocalDate.now()): Int? =
        birthYear?.let { today.year - it }?.takeIf { it in 5..120 }

    /**
     * Smooths daily ups and downs from water and food. Each day moves the trend
     * 10% toward the scale reading, so one heavy morning barely shifts it.
     */
    fun trend(entries: List<Pair<LocalDate, Double>>): List<TrendPoint> {
        val sorted = entries.sortedBy { it.first }
        var trend: Double? = null
        var lastDate: LocalDate? = null
        return sorted.map { (date, weight) ->
            val current = trend
            trend = if (current == null || lastDate == null) {
                weight
            } else {
                val days = ChronoUnit.DAYS.between(lastDate, date).coerceAtLeast(1)
                current + (1 - 0.9.pow(days.toDouble())) * (weight - current)
            }
            lastDate = date
            TrendPoint(date, weight, checkNotNull(trend))
        }
    }

    /** Fraction of the way from [startKg] to [goalKg], clamped to 0..1. */
    fun goalProgress(startKg: Double, currentKg: Double, goalKg: Double): Float {
        val total = goalKg - startKg
        if (total == 0.0) return 1f
        return ((currentKg - startKg) / total).coerceIn(0.0, 1.0).toFloat()
    }

    fun localDate(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()

    fun round1(value: Double): Double = (value * 10).roundToInt() / 10.0
}
