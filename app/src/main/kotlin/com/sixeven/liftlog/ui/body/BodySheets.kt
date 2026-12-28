package com.sixeven.liftlog.ui.body

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sixeven.liftlog.ui.components.BmiPreview
import com.sixeven.liftlog.ui.components.GoalWeightField
import com.sixeven.liftlog.ui.components.HeightField
import com.sixeven.liftlog.ui.components.LengthUnitToggle
import com.sixeven.liftlog.ui.components.NumberField
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.components.formatWeight
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Height, weight and waist in one place. Saves as soon as the user taps Save. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BodyMeasurementsSheet(
    onDismiss: () -> Unit,
    viewModel: BodyEditorViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) { viewModel.start() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your measurements", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                LengthUnitToggle(state.imperial, viewModel::setImperial)
            }
            Text(
                if (state.savedHeightCm == null) "Add your height and weight to see your BMI."
                else "Update what changed. Your BMI updates right away.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Re-create the height field when the unit or the loaded value changes.
            key(state.imperial, state.savedHeightCm) {
                HeightField(state.height, viewModel::updateHeight, state.imperial, Modifier.fillMaxWidth())
            }
            NumberField(
                value = state.weight,
                onValue = viewModel::updateWeight,
                label = "Weight",
                suffix = state.unit.name.lowercase(),
                helper = state.latestKg?.let { kg ->
                    "Last weigh-in: ${formatWeight(kg, state.unit)}, ${state.latestDate?.let(::dayLabel).orEmpty()}"
                },
                modifier = Modifier.fillMaxWidth()
            )
            NumberField(
                value = state.waist,
                onValue = viewModel::updateWaist,
                label = "Waist (optional)",
                suffix = if (state.imperial) "in" else "cm",
                helper = "Around your belly button, relaxed",
                modifier = Modifier.fillMaxWidth()
            )
            BmiPreview(state.height, state.weight, state.unit)
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Text(
                "A new weight is saved as today's weigh-in. Weighing again today replaces it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PrimaryButton(
                "Save",
                onClick = { viewModel.saveMeasurements(onDismiss) },
                enabled = !state.isSaving && (state.height.isNotBlank() || state.weight.isNotBlank()),
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Cancel") }
        }
    }
}

/** The weight the user is working toward, on its own. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalWeightSheet(
    onDismiss: () -> Unit,
    viewModel: BodyEditorViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) { viewModel.start() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Goal weight", style = MaterialTheme.typography.titleLarge)
            Text(
                "The weight you're working toward. Later it also sets how much the food coach suggests you eat.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            GoalWeightField(
                unit = state.unit,
                goalWeight = state.goalWeight,
                onGoalWeight = viewModel::updateGoalWeight,
                currentKg = state.latestKg,
                heightCm = state.savedHeightCm,
                modifier = Modifier.fillMaxWidth()
            )
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            PrimaryButton(
                "Save",
                onClick = { viewModel.saveGoal(onDismiss) },
                enabled = !state.isSaving && state.goalWeight.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.align(Alignment.CenterHorizontally)) {
                if (state.goalKg != null) {
                    TextButton(onClick = { viewModel.clearGoal(onDismiss) }) {
                        Text("Remove goal", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    }
}

private fun dayLabel(date: LocalDate): String = when (date) {
    LocalDate.now() -> "today"
    LocalDate.now().minusDays(1) -> "yesterday"
    else -> date.format(DateTimeFormatter.ofPattern("MMM d"))
}
