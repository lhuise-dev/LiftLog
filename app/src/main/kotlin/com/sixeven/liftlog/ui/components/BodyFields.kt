package com.sixeven.liftlog.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sixeven.liftlog.data.model.Sex
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.domain.body.BodyInput
import com.sixeven.liftlog.domain.body.BmiCategory
import com.sixeven.liftlog.domain.body.BodyMetrics
import com.sixeven.liftlog.ui.theme.LiftColors
import com.sixeven.liftlog.domain.strength.KG_TO_LB

/** Small "cm | ft·in" switch for heights and waists. */
@Composable
fun LengthUnitToggle(imperial: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(3.dp)
    ) {
        listOf(false to "cm", true to "ft · in").forEach { (value, label) ->
            val selected = imperial == value
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onChange(value) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

/**
 * Height typed in cm, or in feet and inches. Either way [onHeightCm] gets
 * the height in cm as text, so the form only stores one number.
 */
@Composable
fun HeightField(
    heightCm: String,
    onHeightCm: (String) -> Unit,
    imperial: Boolean,
    modifier: Modifier = Modifier
) {
    val cm = parse(heightCm)
    if (!imperial) {
        NumberField(
            value = heightCm,
            onValue = onHeightCm,
            label = "Height",
            suffix = "cm",
            helper = cm?.takeIf { it in BodyInput.HEIGHT_RANGE_CM }?.let(BodyInput::feetAndInches),
            modifier = modifier
        )
        return
    }
    val initial = cm?.let(BodyInput::toFeet)
    var feet by rememberSaveable { mutableStateOf(initial?.first?.toString().orEmpty()) }
    var inches by rememberSaveable { mutableStateOf(initial?.second?.toString().orEmpty()) }
    fun emit() = onHeightCm(BodyInput.cmFromFeet(feet, inches)?.let(BodyInput::heightText).orEmpty())
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NumberField(
            value = feet,
            onValue = { feet = it.take(1); emit() },
            label = "Height (feet)",
            suffix = "ft",
            decimal = false,
            helper = cm?.takeIf { it in BodyInput.HEIGHT_RANGE_CM }?.let { "${Math.round(it)} cm" },
            modifier = Modifier.weight(1f)
        )
        NumberField(
            value = inches,
            onValue = { inches = it.take(2); emit() },
            label = "Inches",
            suffix = "in",
            decimal = false,
            modifier = Modifier.weight(1f)
        )
    }
}

/** Height and current weight: the two numbers BMI needs. */
@Composable
fun BodySizeFields(
    unit: WeightUnit,
    height: String,
    onHeight: (String) -> Unit,
    weight: String,
    onWeight: (String) -> Unit,
    imperial: Boolean,
    onImperial: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Height in", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            LengthUnitToggle(imperial, onImperial)
        }
        key(imperial) { HeightField(height, onHeight, imperial, Modifier.fillMaxWidth()) }
        NumberField(weight, onWeight, "Weight", unit.name.lowercase(), modifier = Modifier.fillMaxWidth())
        BmiPreview(height, weight, unit)
    }
}

/** Live BMI as the user types, so they can see the numbers make sense. */
@Composable
fun BmiPreview(height: String, weight: String, unit: WeightUnit, modifier: Modifier = Modifier) {
    val cm = parse(height)?.takeIf { it in BodyInput.HEIGHT_RANGE_CM }
    val kg = parse(weight)?.let { if (unit == WeightUnit.LB) it / KG_TO_LB else it }?.takeIf { it in BodyInput.WEIGHT_RANGE_KG }
    val bmi = if (cm != null && kg != null) BodyMetrics.bmi(kg, cm) else null
    AnimatedVisibility(bmi != null, modifier) {
        val value = bmi ?: return@AnimatedVisibility
        val category = BmiCategory.of(value)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(category.color.copy(alpha = 0.12f))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("BMI", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(String.format(java.util.Locale.US, "%.1f", value), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Text(category.title, style = MaterialTheme.typography.labelLarge, color = category.color)
        }
    }
}

val BmiCategory.color: Color
    @Composable get() = when (this) {
        BmiCategory.UNDERWEIGHT -> LiftColors.Legs
        BmiCategory.HEALTHY -> LiftColors.Cardio
        BmiCategory.OVERWEIGHT -> LiftColors.Shoulders
        BmiCategory.OBESE -> LiftColors.Ember
    }

/**
 * The weight the user is working toward, with what it means: how much to gain
 * or lose, and the healthy range for their height when known.
 */
@Composable
fun GoalWeightField(
    unit: WeightUnit,
    goalWeight: String,
    onGoalWeight: (String) -> Unit,
    currentKg: Double?,
    heightCm: Double?,
    modifier: Modifier = Modifier
) {
    val goalKg = parse(goalWeight)?.let { if (unit == WeightUnit.LB) it / KG_TO_LB else it }
    val change = if (goalKg != null && currentKg != null) goalKg - currentKg else null
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        NumberField(
            value = goalWeight,
            onValue = onGoalWeight,
            label = "Goal weight",
            suffix = unit.name.lowercase(),
            helper = change?.let {
                when {
                    kotlin.math.abs(it) < 0.3 -> "Keep your current weight"
                    it > 0 -> "${formatWeight(it, unit)} to gain"
                    else -> "${formatWeight(-it, unit)} to lose"
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        heightCm?.let { cm ->
            val range = BodyMetrics.healthyWeightRange(cm)
            Text(
                "Healthy range for your height: ${formatWeight(range.start, unit, 0)} – ${formatWeight(range.endInclusive, unit, 0)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Age and sex. Only used to estimate daily calorie needs. */
@Composable
fun CalorieDetailsFields(
    age: String,
    onAge: (String) -> Unit,
    sex: Sex?,
    onSex: (Sex) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NumberField(
            value = age,
            onValue = { onAge(it.filter(Char::isDigit).take(3)) },
            label = "Age",
            suffix = "years",
            decimal = false,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Sex", style = MaterialTheme.typography.titleSmall)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp)
        ) {
            Sex.entries.forEach { option ->
                val selected = sex == option
                Text(
                    if (option == Sex.UNSPECIFIED) "Skip" else option.title,
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { onSex(option) }
                        .padding(vertical = 10.dp)
                )
            }
        }
    }
}

internal fun parse(text: String): Double? = text.replace(',', '.').toDoubleOrNull()

@Composable
internal fun NumberField(
    value: String,
    onValue: (String) -> Unit,
    label: String,
    suffix: String? = null,
    modifier: Modifier = Modifier,
    helper: String? = null,
    decimal: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onValue(text.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }.take(6)) },
        label = { Text(label) },
        suffix = suffix?.let { { Text(it) } },
        supportingText = helper?.let { { Text(it) } },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    )
}
