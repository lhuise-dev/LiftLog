package com.sixeven.liftlog.ui.history

import androidx.compose.material.icons.filled.Flag
import com.sixeven.liftlog.data.model.PersonalRecord
import com.sixeven.liftlog.domain.points.PersonalRecordType
import com.sixeven.liftlog.ui.components.formatWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.data.model.WorkoutSession
import com.sixeven.liftlog.ui.components.EmptyState
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LiftTopBar
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.Pill
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.components.SecondaryButton
import com.sixeven.liftlog.ui.components.SectionTitle
import com.sixeven.liftlog.ui.components.StatBlock
import com.sixeven.liftlog.ui.theme.LiftColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val KG_TO_LB = 2.2046226218

@Composable
fun WorkoutHistoryScreen(
    onOpenWorkout: (String) -> Unit,
    embedded: Boolean = false,
    viewModel: WorkoutHistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(if (embedded) Modifier.fillMaxSize() else Modifier.fillMaxSize().statusBarsPadding()) {
        if (!embedded) Text(
            "History",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
        )
        when {
            state.isLoading -> LoadingState()
            state.workouts.isEmpty() -> EmptyState(
                icon = Icons.Filled.History,
                title = "No workouts yet",
                message = "Finish your first workout and it will show up here with all your sets."
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        "${state.workouts.size} workouts logged",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(state.workouts, key = { it.workout.id }) { workout ->
                    WorkoutHistoryCard(workout = workout, onClick = { onOpenWorkout(workout.workout.id) })
                }
            }
        }
    }
}

@Composable
private fun WorkoutHistoryCard(workout: WorkoutSession, onClick: () -> Unit) {
    val date = Date(workout.workout.startedAt)
    LiftCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    SimpleDateFormat("MMM", Locale.getDefault()).format(date).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(SimpleDateFormat("d", Locale.getDefault()).format(date), style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    SimpleDateFormat("EEEE · h:mm a", Locale.getDefault()).format(date),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "${workout.exercises.size} exercises · ${duration(workout)} · ${completedSets(workout)} sets",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    workout.exercises.joinToString { it.exerciseName },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (workout.workout.pointsEarned > 0) {
                Pill("+${workout.workout.pointsEarned}", color = MaterialTheme.colorScheme.primary, icon = Icons.Filled.Bolt)
            } else {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** One exercise's records from this workout, each with its number. */
@Composable
private fun RecordGroupCard(records: List<PersonalRecord>, unit: WeightUnit, isBaseline: Boolean) {
    val accent = if (isBaseline) MaterialTheme.colorScheme.primary else LiftColors.Shoulders
    LiftCard(border = accent.copy(alpha = 0.4f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (isBaseline) Icons.Filled.Flag else Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(records.first().exerciseName, style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(8.dp))
        records.sortedBy { it.type.ordinal }.forEach { record ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Text(
                    when (record.type) {
                        PersonalRecordType.MAX_WEIGHT -> "Heaviest set"
                        PersonalRecordType.EST_1RM -> "Estimated max"
                        PersonalRecordType.MAX_REPS -> "Most reps"
                        PersonalRecordType.VOLUME -> "Total volume"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    when (record.type) {
                        PersonalRecordType.MAX_WEIGHT, PersonalRecordType.EST_1RM -> formatWeight(record.value, unit)
                        PersonalRecordType.MAX_REPS -> "${record.value.toInt()} reps" +
                            (record.weightKg?.takeIf { it > 0 }?.let { " × ${formatWeight(it, unit)}" } ?: "")
                        PersonalRecordType.VOLUME -> formatWeight(record.value, unit, 0)
                    },
                    style = MaterialTheme.typography.titleSmall
                )
            }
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
        LoadingState()
        return
    }
    val session = state.session
    if (session == null) {
        EmptyState(Icons.Filled.History, "Workout not found", "It may have been deleted.", actionLabel = "Done", onAction = onDone)
        return
    }
    val volumeKg = session.exercises.sumOf { exercise ->
        exercise.sets.filter { it.isCompleted }.sumOf { it.weightKg * it.reps }
    }
    val factor = if (state.unit == WeightUnit.LB) KG_TO_LB else 1.0
    Column(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface)))
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Box(
                        Modifier.size(64.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Workout complete!", style = MaterialTheme.typography.headlineMedium)
                    Text(formatDate(session.workout.startedAt), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "+${session.workout.pointsEarned} points",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (session.workout.pointsEarned == 0) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Workouts earn points when they last at least 10 minutes and include 3 or more completed working sets (max 2 point-earning workouts per day).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
            LiftCard {
                Row(Modifier.fillMaxWidth()) {
                    StatBlock(duration(session), "Duration", Modifier.weight(1f))
                    StatBlock("${completedSets(session)}", "Sets", Modifier.weight(1f))
                    StatBlock(
                        "%,.0f".format(Locale.getDefault(), volumeKg * factor),
                        "Volume (${state.unit.name.lowercase()})",
                        Modifier.weight(1f)
                    )
                }
            }
            if (state.workoutAwards.isNotEmpty()) {
                SectionTitle("Points breakdown")
                LiftCard {
                    state.workoutAwards.forEach { award ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            Text(award.description, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text("+${award.amount}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            val (baseline, records) = state.workoutRecords.partition { it.exerciseSlug in state.firstTimeSlugs }
            if (records.isNotEmpty()) {
                SectionTitle("New personal records")
                records.groupBy { it.exerciseSlug }.values.forEach { group ->
                    RecordGroupCard(group, state.unit, isBaseline = false)
                }
            }
            if (baseline.isNotEmpty()) {
                SectionTitle("Starting numbers", subtitle = "First time logged. Beat these next session.")
                baseline.groupBy { it.exerciseSlug }.values.forEach { group ->
                    RecordGroupCard(group, state.unit, isBaseline = true)
                }
            }
            state.rankProgress?.let { rank ->
                LiftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("${rank.currentTier.name} · ${rank.totalPoints} points", style = MaterialTheme.typography.titleSmall)
                            rank.nextTier?.let {
                                Text(
                                    "${(rank.pointsToNextTier - rank.pointsIntoCurrentTier).coerceAtLeast(0)} points to ${it.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            SectionTitle("Exercises")
            session.exercises.forEach { exercise ->
                LiftCard {
                    Text(exercise.exerciseName, style = MaterialTheme.typography.titleSmall)
                    val done = exercise.sets.filter { it.isCompleted }
                    if (done.isEmpty()) {
                        Text("No completed sets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    done.forEach { set ->
                        Text(
                            "Set ${set.setNumber}: ${formatWeight(set.weightKg * factor)} ${state.unit.name.lowercase()} × ${set.reps}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Box(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            PrimaryButton("Done", onClick = onDone, modifier = Modifier.fillMaxWidth())
        }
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
            text = { Text("This removes the workout and its sets. Points and records will be recalculated.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteWorkout()
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    Column(Modifier.fillMaxSize()) {
        LiftTopBar(
            title = "Workout details",
            onBack = onBack,
            actions = {
                androidx.compose.material3.IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete workout", tint = MaterialTheme.colorScheme.error)
                }
            }
        )
        if (state.isLoading) {
            LoadingState()
            return@Column
        }
        val session = state.session
        if (session == null) {
            EmptyState(Icons.Filled.History, "Workout not found", "It may have been deleted.")
            return@Column
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LiftCard {
                Text(formatDate(session.workout.startedAt), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth()) {
                    StatBlock(duration(session), "Duration", Modifier.weight(1f))
                    StatBlock("${completedSets(session)}", "Sets", Modifier.weight(1f))
                    StatBlock("+${session.workout.pointsEarned}", "Points", Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                }
            }
            session.exercises.forEach { exercise ->
                LiftCard {
                    Text(exercise.exerciseName, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    exercise.sets.forEach { set ->
                        val draft = state.setDrafts[set.id]
                        val displayWeight = if (state.unit == WeightUnit.LB) set.weightKg * KG_TO_LB else set.weightKg
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "${set.setNumber}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (set.isCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(22.dp)
                            )
                            OutlinedTextField(
                                value = draft?.weight ?: "%.1f".format(Locale.getDefault(), displayWeight),
                                onValueChange = { viewModel.updateSetWeight(set.id, it) },
                                label = { Text(state.unit.name) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draft?.reps ?: set.reps.toString(),
                                onValueChange = { viewModel.updateSetReps(set.id, it) },
                                label = { Text("Reps") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { viewModel.saveSet(set.id) },
                                enabled = draft != null && session.workout.endedAt != null && state.savingSetId != set.id
                            ) { Text(if (state.savingSetId == set.id) "…" else "Save") }
                        }
                    }
                }
            }
            OutlinedTextField(
                value = state.notes,
                onValueChange = viewModel::updateNotes,
                label = { Text("Workout notes") },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            SecondaryButton("Save notes", onClick = viewModel::saveNotes, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun completedSets(session: WorkoutSession): Int =
    session.exercises.sumOf { exercise -> exercise.sets.count { it.isCompleted } }

private fun duration(session: WorkoutSession): String {
    val end = session.workout.endedAt ?: System.currentTimeMillis()
    val totalMinutes = TimeUnit.MILLISECONDS.toMinutes((end - session.workout.startedAt).coerceAtLeast(0))
    return if (totalMinutes >= 60) "${totalMinutes / 60}h ${totalMinutes % 60}m" else "${totalMinutes}m"
}

private fun formatWeight(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else "%.1f".format(Locale.getDefault(), value)

private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault()).format(Date(timestamp))
