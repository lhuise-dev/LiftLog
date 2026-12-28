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

/** Height, weight and waist from the measurements form, all in metric. */
data class MeasurementInput(
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val waistCm: Double? = null,
    val error: String? = null
)

object BodyInput {
    const val CM_PER_INCH = 2.54
    val HEIGHT_RANGE_CM = 100.0..250.0
    /** Waists outside this are almost surely a typo (or height typed in the wrong box). */
    val WAIST_RANGE_CM = 50.0..200.0
    val WEIGHT_RANGE_KG = 25.0..350.0
    const val MIN_AGE = 10
    const val MAX_AGE = 100

    fun parse(
        height: String,
        weight: String,
        goalWeight: String,
        age: String,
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
        val years = age.trim().toIntOrNull()
        if (age.isNotBlank() && (years == null || years !in MIN_AGE..MAX_AGE)) {
            return BodyInputResult(error = "Enter an age between $MIN_AGE and $MAX_AGE.")
        }
        // Only the year is stored, so the age keeps counting up by itself.
        return BodyInputResult(heightCm, weightKg, goalKg, years?.let { today.year - it })
    }

    /**
     * Validates the measurements form. Height is in cm (feet and inches are
     * converted before this); the waist is in inches when [imperialLengths].
     */
    fun parseMeasurements(
        height: String,
        weight: String,
        waist: String,
        unit: WeightUnit,
        imperialLengths: Boolean
    ): MeasurementInput {
        val base = parse(height, weight, "", "", unit)
        if (base.error != null) return MeasurementInput(error = base.error)
        val waistValue = number(waist)
        val waistCm = waistValue?.let { if (imperialLengths) it * CM_PER_INCH else it }
        if (waist.isNotBlank() && (waistCm == null || waistCm !in WAIST_RANGE_CM)) {
            return MeasurementInput(
                error = if (imperialLengths) "Enter a waist between 20 and 79 in, measured around your belly button."
                else "Enter a waist between 50 and 200 cm, measured around your belly button."
            )
        }
        if (waistCm != null && base.weightKg == null) {
            return MeasurementInput(error = "Add your weight to log your waist.")
        }
        return MeasurementInput(base.heightCm, base.weightKg, waistCm)
    }

    /** Height in cm from feet and inches; blank parts count as 0, both blank gives null. */
    fun cmFromFeet(feet: String, inches: String): Double? {
        if (feet.isBlank() && inches.isBlank()) return null
        val ft = number(feet) ?: 0.0
        val inch = number(inches) ?: 0.0
        return (ft * 12 + inch) * CM_PER_INCH
    }

    /** Whole feet and inches for a height in cm, e.g. 170 → (5, 7). */
    fun toFeet(cm: Double): Pair<Int, Int> {
        val totalInches = Math.round(cm / CM_PER_INCH).toInt()
        return totalInches / 12 to totalInches % 12
    }

    fun lengthText(cm: Double?, imperial: Boolean): String =
        cm?.let { trim(if (imperial) it / CM_PER_INCH else it) }.orEmpty()

    /** Text for an input field, in the user's unit, without trailing zeros. */
    fun weightText(kg: Double?, unit: WeightUnit): String =
        kg?.let { trim(if (unit == WeightUnit.LB) it * KG_TO_LB else it) }.orEmpty()

    fun heightText(cm: Double?): String = cm?.let(::trim).orEmpty()

    fun ageText(birthYear: Int?, today: LocalDate = LocalDate.now()): String =
        birthYear?.let { (today.year - it).toString() }.orEmpty()

    /** "5 ft 7 in" for a height in cm, as a helper under the field. */
    fun feetAndInches(cm: Double): String {
        val (feet, inches) = toFeet(cm)
        return "$feet ft $inches in"
    }

    private fun toKg(value: Double, unit: WeightUnit) = if (unit == WeightUnit.LB) value / KG_TO_LB else value

    private fun number(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    private fun trim(value: Double): String =
        String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')
}
