package com.sixeven.liftlog.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.ImageLoader
import coil3.compose.AsyncImage

@Composable
fun WorkoutHomeScreen(
    imageLoader: ImageLoader,
    onOpenWorkout: (String) -> Unit,
    onEditRoutine: (String) -> Unit,
    onCreateRoutine: () -> Unit,
    onBrowseExercises: () -> Unit,
    viewModel: WorkoutHomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.pendingWorkoutId) {
        state.pendingWorkoutId?.let { id ->
            viewModel.consumePendingWorkout()
            onOpenWorkout(id)
        }
    }

    if (state.isLoading) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = state.avatarImageSource,
                imageLoader = imageLoader,
                contentDescription = "Profile avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(56.dp).clip(CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.profile?.nickname.orEmpty(),
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "${state.rankProgress?.currentTier?.name ?: "Rookie"} · " +
                        "${state.rankProgress?.totalPoints ?: 0} points",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (state.activeWorkoutId != null) {
            Button(
                onClick = { state.activeWorkoutId?.let(onOpenWorkout) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Resume workout")
            }
        } else {
            Button(
                onClick = viewModel::startEmptyWorkout,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Start empty workout")
            }
        }
        OutlinedButton(
            onClick = onBrowseExercises,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Exercise library")
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Routines", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onCreateRoutine) { Text("Create routine") }
        }

        if (state.routines.isEmpty()) {
            Text(
                "Create a routine for workouts you repeat. Your routines are stored only on this device.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            state.routines.forEach { routine ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(routine.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${routine.exercises.size} exercises",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        routine.notes.takeIf(String::isNotBlank)?.let { Text(it) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { viewModel.startRoutine(routine.id) }) {
                                Text("Start")
                            }
                            OutlinedButton(onClick = { onEditRoutine(routine.id) }) {
                                Text("Edit")
                            }
                            TextButton(onClick = { viewModel.deleteRoutine(routine.id) }) {
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
fun RoutineEditorScreen(
    navController: androidx.navigation.NavHostController,
    onDone: () -> Unit,
    viewModel: RoutineEditorViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()

    LaunchedEffect(entry) {
        val handle = entry?.savedStateHandle ?: return@LaunchedEffect
        val selectedSlug = handle.get<String>("selectedExerciseSlug")
        if (selectedSlug != null) {
            viewModel.addExercise(selectedSlug)
            handle.remove<String>("selectedExerciseSlug")
        }
    }
    LaunchedEffect(state.saved) {
        if (state.saved) onDone()
    }

    if (state.isLoading) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
        }
        return
    }
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (state.id == null) "Create routine" else "Edit routine",
            style = MaterialTheme.typography.headlineSmall
        )
        androidx.compose.material3.OutlinedTextField(
            value = state.name,
            onValueChange = viewModel::updateName,
            label = { Text("Routine name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        androidx.compose.material3.OutlinedTextField(
            value = state.notes,
            onValueChange = viewModel::updateNotes,
            label = { Text("Notes") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Exercises", style = MaterialTheme.typography.titleMedium)
            OutlinedButton(onClick = { navController.navigate("exercisePicker/routine") }) {
                Text("Add exercise")
            }
        }
        if (state.exercises.isEmpty()) {
            Text("Add at least one exercise to this routine.")
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.exercises, key = { it.exerciseSlug }) { exercise ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(exercise.exerciseName, style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                androidx.compose.material3.OutlinedTextField(
                                    value = exercise.targetSets.toString(),
                                    onValueChange = {
                                        viewModel.updateTargetSets(exercise.exerciseSlug, it)
                                    },
                                    label = { Text("Sets") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                androidx.compose.material3.OutlinedTextField(
                                    value = exercise.targetReps.toString(),
                                    onValueChange = {
                                        viewModel.updateTargetReps(exercise.exerciseSlug, it)
                                    },
                                    label = { Text("Reps") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            TextButton(
                                onClick = { viewModel.removeExercise(exercise.exerciseSlug) }
                            ) { Text("Remove") }
                        }
                    }
                }
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = viewModel::save,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isSaving) CircularProgressIndicator() else Text("Save routine")
        }
    }
}
