package com.sixeven.liftlog.domain.body

import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.domain.strength.KG_TO_LB
import java.time.LocalDate
import java.util.Locale

/** Parsed body details. A blank field gives null; a bad one gives an [error]. */
data class BodyInputResult(
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val goalWeightKg: Double? = null,
    val birthYear: Int? = null,
    val error: String? = null
)

object BodyInput {
    val HEIGHT_RANGE_CM = 100.0..250.0
    val WEIGHT_RANGE_KG = 25.0..350.0
    const val MIN_AGE = 10

    fun parse(
        height: String,
        weight: String,
        goalWeight: String,
        birthYear: String,
        unit: WeightUnit,
        today: LocalDate = LocalDate.now()
    ): BodyInputResult {
        val heightCm = number(height)
        if (height.isNotBlank() && (heightCm == null || heightCm !in HEIGHT_RANGE_CM)) {
            return BodyInputResult(error = "Enter a height between 100 and 250 cm.")
        }
        val weightKg = number(weight)?.let { toKg(it, unit) }
        if (weight.isNotBlank() && (weightKg == null || weightKg !in WEIGHT_RANGE_KG)) {
            return BodyInputResult(error = "Enter a realistic current weight.")
        }
        val goalKg = number(goalWeight)?.let { toKg(it, unit) }
        if (goalWeight.isNotBlank() && (goalKg == null || goalKg !in WEIGHT_RANGE_KG)) {
            return BodyInputResult(error = "Enter a realistic goal weight.")
        }
        val year = birthYear.trim().toIntOrNull()
        val maxYear = today.year - MIN_AGE
        if (birthYear.isNotBlank() && (year == null || year !in 1920..maxYear)) {
            return BodyInputResult(error = "Enter a birth year between 1920 and $maxYear.")
        }
        return BodyInputResult(heightCm, weightKg, goalKg, year)
    }

    /** Text for an input field, in the user's unit, without trailing zeros. */
    fun weightText(kg: Double?, unit: WeightUnit): String =
        kg?.let { trim(if (unit == WeightUnit.LB) it * KG_TO_LB else it) }.orEmpty()

    fun heightText(cm: Double?): String = cm?.let(::trim).orEmpty()

    /** "5 ft 7 in" for a height in cm, as a helper under the field. */
    fun feetAndInches(cm: Double): String {
        val totalInches = Math.round(cm / 2.54).toInt()
        return "${totalInches / 12} ft ${totalInches % 12} in"
    }

    private fun toKg(value: Double, unit: WeightUnit) = if (unit == WeightUnit.LB) value / KG_TO_LB else value

    private fun number(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    private fun trim(value: Double): String =
        String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')
}
