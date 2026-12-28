package com.sixeven.liftlog.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sixeven.liftlog.data.model.Sex
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.domain.body.BodyInput

/**
 * Height, weight, goal weight, birth year and sex, shared by onboarding and
 * Profile. Pass null for [weight] to hide the current-weight field.
 */
@Composable
fun BodyFields(
    unit: WeightUnit,
    height: String,
    onHeight: (String) -> Unit,
    goalWeight: String,
    onGoalWeight: (String) -> Unit,
    birthYear: String,
    onBirthYear: (String) -> Unit,
    sex: Sex?,
    onSex: (Sex) -> Unit,
    modifier: Modifier = Modifier,
    weight: String? = null,
    onWeight: (String) -> Unit = {}
) {
    val unitLabel = unit.name.lowercase()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField(
                value = height,
                onValue = onHeight,
                label = "Height",
                suffix = "cm",
                helper = height.replace(',', '.').toDoubleOrNull()
                    ?.takeIf { it in BodyInput.HEIGHT_RANGE_CM }
                    ?.let(BodyInput::feetAndInches),
                modifier = Modifier.weight(1f)
            )
            NumberField(
                value = birthYear,
                onValue = { onBirthYear(it.filter(Char::isDigit).take(4)) },
                label = "Birth year",
                decimal = false,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (weight != null) {
                NumberField(weight, onWeight, "Current weight", unitLabel, modifier = Modifier.weight(1f))
            }
            NumberField(goalWeight, onGoalWeight, "Goal weight", unitLabel, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(2.dp))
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
        Text(
            "Used only to estimate your calorie needs. Everything here stays on this phone.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NumberField(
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
