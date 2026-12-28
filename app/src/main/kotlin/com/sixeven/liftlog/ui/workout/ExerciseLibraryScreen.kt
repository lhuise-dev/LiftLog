package com.sixeven.liftlog.ui.workout

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.sixeven.liftlog.data.model.Exercise
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    onExerciseSelected: (String) -> Unit,
    selectionMode: Boolean = false,
    viewModel: ExerciseLibraryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.showCustomExerciseDialog) {
        AlertDialog(
            onDismissRequest = viewModel::closeCustomExerciseDialog,
            title = { Text("Add custom exercise") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.customName,
                        onValueChange = viewModel::updateCustomName,
                        label = { Text("Exercise name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = state.customMuscle,
                        onValueChange = viewModel::updateCustomMuscle,
                        label = { Text("Muscle group") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = state.customEquipment,
                        onValueChange = viewModel::updateCustomEquipment,
                        label = { Text("Equipment") },
                        singleLine = true
                    )
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::saveCustomExercise) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeCustomExerciseDialog) { Text("Cancel") }
            }
        )
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = viewModel::refreshCatalog,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (selectionMode) "Choose an exercise" else "Exercise library",
                    style = MaterialTheme.typography.headlineSmall
                )
                OutlinedButton(onClick = viewModel::openCustomExerciseDialog) {
                    Text("Add custom")
                }
            }
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::updateQuery,
                label = { Text("Search exercises") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (state.muscles.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.selectedMuscle == null,
                            onClick = { viewModel.selectMuscle(null) },
                            label = { Text("All muscles") }
                        )
                    }
                    items(state.muscles) { muscle ->
                        FilterChip(
                            selected = state.selectedMuscle == muscle,
                            onClick = {
                                viewModel.selectMuscle(
                                    if (state.selectedMuscle == muscle) null else muscle
                                )
                            },
                            label = { Text(muscle) }
                        )
                    }
                }
            }
            if (state.equipmentOptions.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = state.selectedEquipment == null,
                            onClick = { viewModel.selectEquipment(null) },
                            label = { Text("All equipment") }
                        )
                    }
                    items(state.equipmentOptions) { equipment ->
                        FilterChip(
                            selected = state.selectedEquipment == equipment,
                            onClick = {
                                viewModel.selectEquipment(
                                    if (state.selectedEquipment == equipment) null else equipment
                                )
                            },
                            label = { Text(equipment) }
                        )
                    }
                }
            }
            if (!state.catalogAvailable && state.error != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "The exercise library needs an internet connection for its first download.",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "Custom exercises and workout logging are still available offline.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        state.error?.let { error ->
                            Text(error, style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = viewModel::refreshCatalog) { Text("Retry") }
                    }
                }
            }
            if (state.filteredExercises.isEmpty() && state.isRefreshing) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.filteredExercises, key = { it.slug }) { exercise ->
                        ExerciseListItem(
                            exercise = exercise,
                            onClick = { onExerciseSelected(exercise.slug) }
                        )
                    }
                    if (state.filteredExercises.isEmpty() && state.catalogAvailable) {
                        item {
                            Text(
                                "No exercises match these filters.",
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExerciseListItem(exercise: Exercise, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(exercise.name, style = MaterialTheme.typography.titleMedium)
            Text(
                listOf(exercise.primaryMuscles.joinToString(), exercise.equipment)
                    .filter(String::isNotBlank)
                    .joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (exercise.isCustom) {
                Text("Custom", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
fun ExerciseDetailScreen(
    imageLoader: ImageLoader,
    onBack: () -> Unit,
    viewModel: ExerciseDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var frameIndex by remember(state.frameSources) { mutableIntStateOf(0) }

    LaunchedEffect(state.frameSources) {
        while (state.frameSources.isNotEmpty()) {
            delay(600)
            frameIndex = (frameIndex + 1) % state.frameSources.size
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("Back to exercises") }
        if (state.isLoading) {
            CircularProgressIndicator()
            return@Column
        }
        val exercise = state.exercise
        if (exercise == null) {
            Text("This exercise is not available in the offline catalog.")
            return@Column
        }

        Text(exercise.name, style = MaterialTheme.typography.headlineMedium)
        if (state.frameSources.isNotEmpty()) {
            AnimatedContent(targetState = frameIndex, label = "exercise movement frame") { index ->
                AsyncImage(
                    model = state.frameSources[index],
                    imageLoader = imageLoader,
                    contentDescription = "${exercise.name} movement",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(300.dp)
                )
            }
        }
        Text(
            listOf(exercise.primaryMuscles.joinToString(), exercise.equipment)
                .filter(String::isNotBlank)
                .joinToString(" · "),
            style = MaterialTheme.typography.titleMedium
        )
        Text("Instructions", style = MaterialTheme.typography.titleLarge)
        if (exercise.instructions.isEmpty()) {
            Text("No instructions are available for this exercise.")
        } else {
            exercise.instructions.forEachIndexed { index, instruction ->
                Text("${index + 1}. $instruction")
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}
