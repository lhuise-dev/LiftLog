package com.sixeven.liftlog.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sixeven.liftlog.data.model.WorkoutSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun WorkoutHistoryScreen(
    onOpenWorkout: (String) -> Unit,
    viewModel: WorkoutHistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.isLoading) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
        }
    } else if (state.workouts.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Your finished workouts will appear here.")
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.workouts, key = { it.workout.id }) { workout ->
                WorkoutHistoryCard(workout = workout, onClick = {
                    onOpenWorkout(workout.workout.id)
                })
            }
        }
    }
}

@Composable
private fun WorkoutHistoryCard(workout: WorkoutSession, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                formatDate(workout.workout.startedAt),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                "${workout.exercises.size} exercises · ${duration(workout)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                workout.exercises.joinToString { it.exerciseName },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun WorkoutSummaryScreen(
    onDone: () -> Unit,
    viewModel: PastWorkoutViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    if (state.isLoading) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val session = state.session
    if (session == null) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("Workout not found.")
            TextButton(onClick = onDone) { Text("Done") }
        }
        return
    }
    val completedSets = session.exercises.sumOf { exercise ->
        exercise.sets.count { it.isCompleted }
    }
    val volumeKg = session.exercises.sumOf { exercise ->
        exercise.sets.filter { it.isCompleted }.sumOf { it.weightKg * it.reps }
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Workout complete", style = MaterialTheme.typography.headlineMedium)
        Text(formatDate(session.workout.startedAt), style = MaterialTheme.typography.titleMedium)
        Text("Duration: ${duration(session)}")
        Text("Exercises: ${session.exercises.size}")
        Text("Completed sets: $completedSets")
        Text("Volume: ${"%.1f".format(Locale.getDefault(), volumeKg)} kg")
        Text("Points earned: ${session.workout.pointsEarned}")
        if (state.workoutAwards.isNotEmpty()) {
            Text("Points breakdown", style = MaterialTheme.typography.titleMedium)
            state.workoutAwards.forEach { award ->
                Text("+${award.amount} · ${award.description}")
            }
        }
        Text("Personal records", style = MaterialTheme.typography.titleMedium)
        if (state.workoutRecords.isEmpty()) {
            Text("No personal records set in this workout.")
        } else {
            state.workoutRecords.forEach { record ->
                Text("${record.exerciseName} · ${record.type.name.replace('_', ' ')}")
            }
        }
        state.rankProgress?.let { rank ->
            Text("Current rank: ${rank.currentTier.name} · ${rank.totalPoints} points")
            rank.nextTier?.let {
                Text("${rank.pointsToNextTier - rank.pointsIntoCurrentTier} points to ${it.name}")
            }
        }
        session.exercises.forEach { exercise ->
            Text(exercise.exerciseName, style = MaterialTheme.typography.titleSmall)
            exercise.sets.filter { it.isCompleted }.forEach { set ->
                Text("Set ${set.setNumber}: ${set.weightKg} kg × ${set.reps}")
            }
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Done") }
    }
}

@Composable
fun PastWorkoutScreen(
    onBack: () -> Unit,
    viewModel: PastWorkoutViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showDeleteDialog by remember { mutableStateOf(false) }
    LaunchedEffect(state.deleteComplete) {
        if (state.deleteComplete) onBack()
    }
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete workout?") },
            text = { Text("This will remove the workout and its sets.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteWorkout()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (state.isLoading) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val session = state.session
    if (session == null) {
        Column(Modifier.fillMaxSize().padding(24.dp)) {
            Text("Workout not found.")
            TextButton(onClick = onBack) { Text("Back") }
        }
        return
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Workout details", style = MaterialTheme.typography.headlineSmall)
        Text(formatDate(session.workout.startedAt))
        Text("Duration: ${duration(session)}")
        session.exercises.forEach { exercise ->
            Text(exercise.exerciseName, style = MaterialTheme.typography.titleMedium)
            exercise.sets.forEach { set ->
            val draft = state.setDrafts[set.id]
            val displayWeight = if (state.unit == com.sixeven.liftlog.data.model.WeightUnit.LB) {
                set.weightKg * 2.2046226218
            } else {
                set.weightKg
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Set ${set.setNumber}" +
                        if (set.isCompleted) " · completed" else " · not completed"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft?.weight
                            ?: "%.1f".format(java.util.Locale.getDefault(), displayWeight),
                        onValueChange = { viewModel.updateSetWeight(set.id, it) },
                        label = { Text(state.unit.name) },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = draft?.reps ?: set.reps.toString(),
                        onValueChange = { viewModel.updateSetReps(set.id, it) },
                        label = { Text("Reps") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Button(
                        onClick = { viewModel.saveSet(set.id) },
                        enabled = draft != null && session.workout.endedAt != null &&
                            state.savingSetId != set.id
                    ) {
                        Text(if (state.savingSetId == set.id) "Saving" else "Save")
                    }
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
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::saveNotes) { Text("Save notes") }
            OutlinedButton(onClick = { showDeleteDialog = true }) { Text("Delete workout") }
        }
        TextButton(onClick = onBack) { Text("Back to history") }
    }
}

private fun duration(session: WorkoutSession): String {
    val end = session.workout.endedAt ?: System.currentTimeMillis()
    val totalMinutes = TimeUnit.MILLISECONDS.toMinutes(
        (end - session.workout.startedAt).coerceAtLeast(0)
    )
    return "${totalMinutes / 60}h ${totalMinutes % 60}m"
}

private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()).format(Date(timestamp))
