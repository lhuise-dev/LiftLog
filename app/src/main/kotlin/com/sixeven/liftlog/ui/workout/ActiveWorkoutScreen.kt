package com.sixeven.liftlog.ui.workout

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.sixeven.liftlog.data.model.SetType
import com.sixeven.liftlog.data.model.WeightUnit
import java.util.concurrent.TimeUnit

@Composable
fun ActiveWorkoutScreen(
    navController: NavHostController,
    onFinish: (String, String?) -> Unit,
    onDiscard: () -> Unit,
    viewModel: ActiveWorkoutViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val context = LocalContext.current
    var showDiscardDialog by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    LaunchedEffect(entry) {
        val handle = entry?.savedStateHandle ?: return@LaunchedEffect
        val selectedSlug = handle.get<String>("selectedExerciseSlug")
        if (selectedSlug != null) {
            viewModel.addExercise(selectedSlug)
            handle.remove<String>("selectedExerciseSlug")
        }
    }
    LaunchedEffect(state.finishComplete) {
        if (state.finishComplete) {
            val workoutId = state.session?.workout?.id ?: return@LaunchedEffect
            onFinish(workoutId, state.rankUpName)
        }
    }
    LaunchedEffect(state.discardComplete) {
        if (state.discardComplete) onDiscard()
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard workout?") },
            text = { Text("This removes the in-progress workout and all of its sets.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    viewModel.discardWorkout()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) { Text("Keep workout") }
            }
        )
    }

    if (state.isLoading) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Active workout", style = MaterialTheme.typography.headlineMedium)
        Button(
            onClick = { navController.navigate("exercisePicker/workout") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add exercise")
        }
        state.restTimerRemaining?.let { remaining ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Rest ${formatDuration(remaining)}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.adjustRestTimer(-15) }) {
                            Text("−15s")
                        }
                        OutlinedButton(onClick = { viewModel.adjustRestTimer(15) }) {
                            Text("+15s")
                        }
                        TextButton(onClick = viewModel::skipRestTimer) { Text("Skip") }
                    }
                }
            }
        }
        state.session?.exercises.orEmpty().forEach { exercise ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(exercise.exerciseName, style = MaterialTheme.typography.titleMedium)
                    state.previousSets[exercise.exerciseSlug]?.takeIf { it.isNotEmpty() }?.let { previous ->
                        Text(
                            "Previous: " + previous.joinToString { set ->
                                "${viewModel.formatWeightForDisplay(set.weightKg)} " +
                                    "${state.unit.name} × ${set.reps}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    exercise.sets.forEach { set ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Set ${set.setNumber}", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.width(8.dp))
                            OutlinedTextField(
                                value = state.weightDrafts[set.id] ?: "",
                                onValueChange = { viewModel.updateWeight(set.id, it) },
                                label = { Text(state.unit.name) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            OutlinedTextField(
                                value = state.repsDrafts[set.id] ?: "",
                                onValueChange = { viewModel.updateReps(set.id, it) },
                                label = { Text("Reps") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = set.isCompleted,
                                onCheckedChange = { viewModel.completeSet(set.id, it) }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            SetType.values().forEach { type ->
                                FilterChip(
                                    selected = set.setType == type,
                                    onClick = { viewModel.updateSetType(set.id, type) },
                                    label = { Text(type.name.lowercase().replaceFirstChar(Char::uppercase)) }
                                )
                            }
                        }
                    }
                    TextButton(onClick = { viewModel.addSet(exercise.id) }) {
                        Text("Add set")
                    }
                }
            }
        }
        OutlinedTextField(
            value = state.notes,
            onValueChange = viewModel::updateNotes,
            label = { Text("Workout notes") },
            modifier = Modifier.fillMaxWidth()
        )
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = viewModel::finishWorkout,
            enabled = !state.isFinishing,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isFinishing) CircularProgressIndicator() else Text("Finish workout")
        }
        OutlinedButton(
            onClick = { showDiscardDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Discard workout")
        }
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val minutes = TimeUnit.SECONDS.toMinutes(totalSeconds.toLong())
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}
