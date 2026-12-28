package com.sixeven.liftlog.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sixeven.liftlog.domain.catalog.BodyPart
import com.sixeven.liftlog.domain.catalog.RepScheme
import com.sixeven.liftlog.domain.catalog.RepSchemes
import com.sixeven.liftlog.ui.bodypart.ExerciseRow
import com.sixeven.liftlog.ui.bodypart.ExerciseRowItem
import com.sixeven.liftlog.ui.components.CoachStep
import com.sixeven.liftlog.ui.components.CoachTour
import com.sixeven.liftlog.ui.components.CoachTourTrigger
import com.sixeven.liftlog.ui.components.EmptyState
import com.sixeven.liftlog.ui.components.coachTarget
import com.sixeven.liftlog.ui.components.ExerciseFrameViewer
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LiftTopBar
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.Pill
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.components.SectionTitle
import com.sixeven.liftlog.ui.components.Stepper
import com.sixeven.liftlog.ui.components.accent
import com.sixeven.liftlog.ui.components.icon
import com.sixeven.liftlog.ui.theme.LiftColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    onExerciseSelected: (String) -> Unit,
    onBack: () -> Unit,
    selectionMode: Boolean = false,
    viewModel: ExerciseLibraryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    if (state.showCustomExerciseDialog) {
        AlertDialog(
            onDismissRequest = viewModel::closeCustomExerciseDialog,
            title = { Text("Custom exercise") },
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
            confirmButton = { TextButton(onClick = viewModel::saveCustomExercise) { Text("Save") } },
            dismissButton = { TextButton(onClick = viewModel::closeCustomExerciseDialog) { Text("Cancel") } }
        )
    }

    Column(Modifier.fillMaxSize()) {
        LiftTopBar(
            title = if (selectionMode) "Add an exercise" else "Exercise library",
            onBack = onBack,
            actions = {
                TextButton(onClick = viewModel::openCustomExerciseDialog) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Custom")
                }
            }
        )
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refreshCatalog,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = viewModel::updateQuery,
                        placeholder = { Text("Search ${state.exercises.size} exercises") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    )
                }
                if (state.muscles.isNotEmpty()) {
                    item {
                        FilterRow(state.muscles, state.selectedMuscle, "All muscles", viewModel::selectMuscle)
                    }
                }
                if (state.equipmentOptions.isNotEmpty()) {
                    item {
                        FilterRow(state.equipmentOptions, state.selectedEquipment, "Any equipment", viewModel::selectEquipment)
                    }
                }
                if (!state.catalogAvailable && state.error != null) {
                    item {
                        EmptyState(
                            icon = Icons.Filled.CloudOff,
                            title = "Library not downloaded yet",
                            message = "Connect to the internet once to download it. Custom exercises still work offline.",
                            actionLabel = "Retry",
                            onAction = viewModel::refreshCatalog
                        )
                    }
                }
                if (state.filteredExercises.isEmpty() && state.isRefreshing) {
                    item { LoadingState(Modifier.height(240.dp)) }
                } else if (state.filteredExercises.isEmpty() && state.catalogAvailable) {
                    item {
                        EmptyState(Icons.Filled.SearchOff, "No matches", "Try a different filter or search term.")
                    }
                }
                items(state.filteredExercises, key = { it.slug }) { exercise ->
                    val part = BodyPart.entries.firstOrNull { exercise in it }
                    ExerciseRow(
                        item = ExerciseRowItem(
                            exercise = exercise,
                            thumbnail = viewModel.thumbnail(exercise),
                            schemeLabel = state.schemeLabel(exercise)
                        ),
                        accent = part?.accent ?: LiftColors.Lime,
                        onClick = { onExerciseSelected(exercise.slug) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                item { Spacer(Modifier.navigationBarsPadding()) }
            }
        }
    }
}

@Composable
private fun FilterRow(
    options: List<String>,
    selected: String?,
    allLabel: String,
    onSelect: (String?) -> Unit
) {
    val colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        containerColor = MaterialTheme.colorScheme.surface
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(selected == null, { onSelect(null) }, { Text(allLabel) }, colors = colors, border = null, shape = RoundedCornerShape(12.dp))
        }
        items(options) { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(if (selected == option) null else option) },
                label = { Text(option) },
                colors = colors,
                border = null,
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExerciseDetailScreen(
    onBack: () -> Unit,
    onOpenWorkout: (String) -> Unit,
    viewModel: ExerciseDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.openWorkoutId) {
        state.openWorkoutId?.let { id ->
            viewModel.consumeOpenWorkout()
            onOpenWorkout(id)
        }
    }

    val exercise = state.exercise
    val accent = state.bodyPart?.accent ?: LiftColors.Lime
    CoachTourTrigger(ExerciseTour, enabled = exercise != null && !state.isLoading)

    Column(Modifier.fillMaxSize()) {
        LiftTopBar(title = state.bodyPart?.title ?: "Exercise", onBack = onBack)
        when {
            state.isLoading -> LoadingState()
            exercise == null -> EmptyState(
                icon = Icons.Filled.CloudOff,
                title = "Exercise unavailable",
                message = "This exercise isn't in your offline library yet."
            )
            else -> {
                Column(
                    Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    if (state.frameSources.isNotEmpty()) {
                        ExerciseFrameViewer(
                            frames = state.frameSources,
                            contentDescription = exercise.name,
                            accent = accent,
                            modifier = Modifier.coachTarget("ex_viewer")
                        )
                    } else {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(28.dp))
                                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.3f), MaterialTheme.colorScheme.surface))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(state.bodyPart?.icon ?: Icons.Filled.FitnessCenter, contentDescription = null, tint = accent, modifier = Modifier.size(56.dp))
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(exercise.name, style = MaterialTheme.typography.headlineMedium)
                        val meta = listOf(
                            exercise.primaryMuscles.joinToString(", "),
                            exercise.equipment
                        ).filter { it.isNotBlank() }.joinToString("  ·  ")
                        if (meta.isNotEmpty()) {
                            Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    if (state.schemes.isNotEmpty()) {
                      Box(Modifier.coachTarget("ex_plan")) {
                        PlanPicker(
                            schemes = state.schemes,
                            selectedId = state.selectedSchemeId,
                            userGoalId = state.userGoal.name,
                            accent = accent,
                            onSelect = viewModel::selectScheme
                        )
                      }
                    }

                    val unit = state.selectedScheme?.unit?.short ?: "reps"
                    LiftCard {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            CompactStepper("Sets", state.sets, viewModel::updateSets, 1..10, Modifier.weight(1f))
                            Box(
                                Modifier
                                    .width(1.dp)
                                    .height(40.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )
                            CompactStepper(
                                if (unit == "reps") "Reps" else unit.replaceFirstChar(Char::uppercase),
                                state.reps,
                                viewModel::updateReps,
                                1..300,
                                Modifier.weight(1f),
                                step = if (unit == "sec") 5 else 1
                            )
                        }
                        state.selectedScheme?.restSeconds?.takeIf { it > 0 }?.let { rest ->
                            Spacer(Modifier.height(12.dp))
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(6.dp))
                                Text("Rest ${rest}s between sets", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    if (exercise.instructions.isNotEmpty()) {
                        SectionTitle("How to do it")
                        exercise.instructions.forEachIndexed { index, step ->
                            Row {
                                Text("${index + 1}", color = accent, style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(24.dp))
                                Text(step, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    state.error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    val unitLabel = state.selectedScheme?.unit?.short ?: "reps"
                    PrimaryButton(
                        text = (if (state.activeWorkoutId != null) "Add to workout" else "Start workout") +
                            " · ${state.sets} × ${state.reps}" + if (unitLabel != "reps") " $unitLabel" else "",
                        onClick = viewModel::startWithExercise,
                        loading = state.isStarting,
                        icon = if (state.activeWorkoutId != null) Icons.Filled.Add else Icons.Filled.PlayArrow,
                        modifier = Modifier.fillMaxWidth().coachTarget("ex_start")
                    )
                }
            }
        }
    }
}

/** Three side-by-side plan options: level on top, sets x reps below. */
@Composable
private fun PlanPicker(
    schemes: List<RepScheme>,
    selectedId: String?,
    userGoalId: String,
    accent: Color,
    onSelect: (String) -> Unit
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        schemes.forEach { scheme ->
            val selected = scheme.id == selectedId
            Column(
                Modifier
                    .weight(1f)
                    .clip(MaterialTheme.shapes.medium)
                    .background(if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface)
                    .border(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                        shape = MaterialTheme.shapes.medium
                    )
                    .clickable { onSelect(scheme.id) }
                    .padding(vertical = 10.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (scheme.id == userGoalId) {
                        // Marks the option that matches the user's goal.
                        Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                        Spacer(Modifier.width(4.dp))
                    }
                    Text(
                        scheme.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    scheme.compactLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun CompactStepper(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    step: Int = 1
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onValueChange((value - step).coerceIn(range)) }, enabled = value > range.first) {
                Icon(Icons.Filled.Remove, contentDescription = "Decrease $label")
            }
            Text(
                "$value",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(44.dp)
            )
            IconButton(onClick = { onValueChange((value + step).coerceIn(range)) }, enabled = value < range.last) {
                Icon(Icons.Filled.Add, contentDescription = "Increase $label")
            }
        }
    }
}

private val ExerciseTour = CoachTour(
    id = "exercise",
    steps = listOf(
        CoachStep(
            "ex_viewer",
            "Watch the movement",
            "The preview loops slowly through the motion. Tap it to pause, swipe to step frame by frame."
        ),
        CoachStep(
            "ex_plan",
            "Pick a plan",
            "It opens on the plan for your goal, marked with a dot. Try another, then fine-tune the sets and reps below."
        ),
        CoachStep(
            "ex_start",
            "Start lifting",
            "Opens a workout with these sets already filled in."
        )
    )
)
