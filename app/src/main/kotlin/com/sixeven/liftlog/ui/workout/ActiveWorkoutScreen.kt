package com.sixeven.liftlog.ui.workout

import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import com.sixeven.liftlog.domain.strength.NextSetSuggestion
import com.sixeven.liftlog.domain.strength.ProgressionAdvisor
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.ui.components.Pill
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import com.sixeven.liftlog.domain.points.PointsCalculator
import com.sixeven.liftlog.ui.components.CoachStep
import com.sixeven.liftlog.ui.components.CoachTour
import com.sixeven.liftlog.ui.components.CoachTourTrigger
import com.sixeven.liftlog.ui.components.coachTarget
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.sixeven.liftlog.data.model.LoggedSet
import com.sixeven.liftlog.data.model.SetType
import com.sixeven.liftlog.data.model.WorkoutExerciseSession
import com.sixeven.liftlog.ui.components.EmptyState
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LiftTopBar
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.components.SecondaryButton
import com.sixeven.liftlog.ui.theme.LiftColors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

@Composable
fun ActiveWorkoutScreen(
    navController: NavHostController,
    onBack: () -> Unit,
    onFinish: (String, String?) -> Unit,
    onDiscard: () -> Unit,
    viewModel: ActiveWorkoutViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val context = LocalContext.current
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showNoPointsDialog by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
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
                }) { Text("Discard", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showDiscardDialog = false }) { Text("Keep going") } }
        )
    }

    if (showNoPointsDialog) {
        AlertDialog(
            onDismissRequest = { showNoPointsDialog = false },
            title = { Text("Finish without points?") },
            text = {
                Text(
                    "Workouts earn points once they last at least 10 minutes and include " +
                        "3 completed working sets. You can keep going, or finish now and save it without points."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showNoPointsDialog = false
                    viewModel.finishWorkout()
                }) { Text("Finish anyway") }
            },
            dismissButton = { TextButton(onClick = { showNoPointsDialog = false }) { Text("Keep going") } }
        )
    }

    val startedAt = state.session?.workout?.startedAt
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startedAt) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        LiftTopBar(
            title = "Workout",
            onBack = onBack,
            actions = {
                if (startedAt != null) {
                    Row(
                        Modifier
                            .padding(end = 12.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(formatElapsed((now - startedAt) / 1000), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        )
        if (state.isLoading) {
            LoadingState()
            return@Column
        }

        val exercises = state.session?.exercises.orEmpty()
        val completed = exercises.sumOf { e -> e.sets.count { it.isCompleted } }
        val total = exercises.sumOf { it.sets.size }
        val workingDone = exercises.sumOf { e -> e.sets.count { it.isCompleted && it.setType == SetType.WORKING } }
        val elapsedMs = if (startedAt != null) (now - startedAt).coerceAtLeast(0) else 0L
        val earnsPoints = workingDone >= PointsCalculator.MIN_COMPLETED_WORKING_SETS &&
            elapsedMs >= PointsCalculator.MIN_WORKOUT_DURATION_MS
        val resting = state.restTimerRemaining != null

        CoachTourTrigger(WorkoutTour, enabled = exercises.isNotEmpty())

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AnimatedVisibility(visible = state.restTimerRemaining != null) {
                RestTimerCard(
                    remaining = state.restTimerRemaining ?: 0,
                    total = state.defaultRestSeconds,
                    onAdjust = viewModel::adjustRestTimer,
                    onSkip = viewModel::skipRestTimer
                )
            }

            if (exercises.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.FitnessCenter,
                    title = "Your workout is empty",
                    message = "Add an exercise to start logging sets.",
                    actionLabel = "Add exercise",
                    onAction = { navController.navigate("exercisePicker/workout") }
                )
            } else {
                PointsChecklist(
                    workingDone = workingDone,
                    elapsedMs = elapsedMs,
                    earnsPoints = earnsPoints,
                    modifier = Modifier.coachTarget("wo_points")
                )
                Text(
                    "$completed of $total sets done",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            exercises.forEachIndexed { index, exercise ->
                ExerciseLogCard(
                    modifier = if (index == 0) Modifier.coachTarget("wo_set") else Modifier,
                    resting = resting,
                    index = index,
                    exercise = exercise,
                    state = state,
                    previousLabel = state.previousSets[exercise.exerciseSlug]?.takeIf { it.isNotEmpty() }?.let { previous ->
                        "Last time: " + previous.joinToString { set ->
                            "${viewModel.formatWeightForDisplay(set.weightKg)}×${set.reps}"
                        }
                    },
                    onWeight = viewModel::updateWeight,
                    onReps = viewModel::updateReps,
                    onComplete = viewModel::completeSet,
                    onCycleType = { set -> viewModel.updateSetType(set.id, set.setType.nextType()) },
                    onAddSet = { viewModel.addSet(exercise.id) },
                    suggestion = state.suggestions[exercise.exerciseSlug],
                    suggestionApplied = exercise.exerciseSlug in state.appliedSuggestions,
                    onApplySuggestion = { viewModel.applySuggestion(exercise) },
                    recordSetId = viewModel.recordSetId(exercise)
                )
            }

            if (exercises.isNotEmpty()) {
                SecondaryButton(
                    text = "Add exercise",
                    onClick = { navController.navigate("exercisePicker/workout") },
                    icon = Icons.Filled.Add,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = state.notes,
                onValueChange = viewModel::updateNotes,
                label = { Text("Workout notes") },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(
                onClick = { showDiscardDialog = true },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) { Text("Discard workout", color = MaterialTheme.colorScheme.error) }
            Spacer(Modifier.height(8.dp))
        }

        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            AnimatedVisibility(visible = state.notice != null) {
                Row(
                    Modifier
                        .padding(bottom = 10.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(state.notice.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                }
            }
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
            }
            PrimaryButton(
                text = "Finish workout",
                onClick = {
                    if (earnsPoints || exercises.isEmpty()) viewModel.finishWorkout() else showNoPointsDialog = true
                },
                loading = state.isFinishing,
                icon = Icons.Filled.Check,
                modifier = Modifier.fillMaxWidth().coachTarget("wo_finish")
            )
        }
    }
}

private fun SetType.nextType(): SetType = when (this) {
    SetType.WORKING -> SetType.WARMUP
    SetType.WARMUP -> SetType.DROP
    SetType.DROP -> SetType.WORKING
}

@Composable
private fun RestTimerCard(remaining: Int, total: Int, onAdjust: (Int) -> Unit, onSkip: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.surface)))
            .border(1.dp, LiftColors.Ember.copy(alpha = 0.4f), MaterialTheme.shapes.large)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { if (total > 0) (remaining.toFloat() / total).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.size(78.dp),
                    color = LiftColors.Ember,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    strokeWidth = 7.dp,
                    strokeCap = StrokeCap.Round
                )
                Text(formatElapsed(remaining.toLong()), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Rest", style = MaterialTheme.typography.titleLarge)
                Text("Breathe. Next set soon.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimerChip("−15s") { onAdjust(-15) }
                    TimerChip("+15s") { onAdjust(15) }
                    TimerChip("End rest", highlight = true, onClick = onSkip)
                }
            }
        }
    }
}

@Composable
private fun TimerChip(label: String, highlight: Boolean = false, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color = if (highlight) LiftColors.OnEmber else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clip(CircleShape)
            .background(if (highlight) LiftColors.Ember else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    )
}

@Composable
private fun ExerciseLogCard(
    modifier: Modifier = Modifier,
    resting: Boolean,
    index: Int,
    exercise: WorkoutExerciseSession,
    state: ActiveWorkoutUiState,
    previousLabel: String?,
    onWeight: (String, String) -> Unit,
    onReps: (String, String) -> Unit,
    onComplete: (String, Boolean) -> Unit,
    onCycleType: (LoggedSet) -> Unit,
    onAddSet: () -> Unit,
    suggestion: NextSetSuggestion? = null,
    suggestionApplied: Boolean = false,
    onApplySuggestion: () -> Unit = {},
    recordSetId: String? = null
) {
    LiftCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text("${index + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(10.dp))
            Text(exercise.exerciseName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            AnimatedVisibility(visible = recordSetId != null, enter = scaleIn() + fadeIn(), exit = fadeOut()) {
                Pill("New PR!", color = LiftColors.Shoulders, icon = Icons.Filled.EmojiEvents)
            }
        }
        previousLabel?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (suggestion != null) {
            Spacer(Modifier.height(10.dp))
            SuggestionRow(
                suggestion = suggestion,
                unit = state.unit,
                applied = suggestionApplied,
                canApply = exercise.sets.any { !it.isCompleted && it.setType == SetType.WORKING },
                onApply = onApplySuggestion
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            HeaderCell("SET", Modifier.width(44.dp))
            HeaderCell(state.unit.name, Modifier.weight(1f))
            HeaderCell("REPS", Modifier.weight(1f))
            HeaderCell("", Modifier.width(48.dp))
        }
        exercise.sets.forEach { set ->
            SetRow(
                set = set,
                weight = state.weightDrafts[set.id].orEmpty(),
                reps = state.repsDrafts[set.id].orEmpty(),
                onWeight = { onWeight(set.id, it) },
                onReps = { onReps(set.id, it) },
                onComplete = { onComplete(set.id, !set.isCompleted) },
                onCycleType = { onCycleType(set) },
                locked = resting && !set.isCompleted,
                isRecord = set.id == recordSetId
            )
        }
        TextButton(onClick = onAddSet, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add set")
        }
        Text(
            "Tap a set number to mark it as warm-up (W) or drop set (D).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** "Try 62.5 kg × 8", worked out from last session, with a one-tap fill. */
@Composable
private fun SuggestionRow(
    suggestion: NextSetSuggestion,
    unit: WeightUnit,
    applied: Boolean,
    canApply: Boolean,
    onApply: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.10f))
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                suggestion.weight?.let { "Try ${ProgressionAdvisor.formatWeight(it, unit)} × ${suggestion.reps}" }
                    ?: "Aim for ${suggestion.reps} reps a set",
                style = MaterialTheme.typography.titleSmall,
                color = accent
            )
            Text(suggestion.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (applied) {
            Icon(Icons.Filled.Check, contentDescription = "Applied", tint = accent, modifier = Modifier.padding(horizontal = 12.dp))
        } else if (canApply) {
            TextButton(onClick = onApply) { Text("Use") }
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun SetRow(
    set: LoggedSet,
    weight: String,
    reps: String,
    onWeight: (String) -> Unit,
    onReps: (String) -> Unit,
    onComplete: () -> Unit,
    onCycleType: () -> Unit,
    locked: Boolean = false,
    isRecord: Boolean = false
) {
    val primary = MaterialTheme.colorScheme.primary
    val rowColor by animateColorAsState(
        if (set.isCompleted) primary.copy(alpha = 0.12f) else Color.Transparent,
        label = "setRow"
    )
    val (badge, badgeColor) = when (set.setType) {
        SetType.WARMUP -> "W" to LiftColors.Shoulders
        SetType.DROP -> "D" to LiftColors.Glutes
        SetType.WORKING -> "${set.setNumber}" to MaterialTheme.colorScheme.onSurface
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(rowColor)
            .padding(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .width(44.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onCycleType),
            contentAlignment = Alignment.Center
        ) {
            if (isRecord) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = "Personal record", tint = LiftColors.Shoulders, modifier = Modifier.size(22.dp))
            } else {
                Text(badge, style = MaterialTheme.typography.titleMedium, color = badgeColor)
            }
        }
        NumberBox(weight, onWeight, KeyboardType.Decimal, Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        NumberBox(reps, onReps, KeyboardType.Number, Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    when {
                        set.isCompleted -> primary
                        locked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                )
                .clickable(onClick = onComplete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (locked) Icons.Filled.Lock else Icons.Filled.Check,
                contentDescription = when {
                    set.isCompleted -> "Mark set incomplete"
                    locked -> "Locked while resting"
                    else -> "Complete set"
                },
                tint = when {
                    set.isCompleted -> MaterialTheme.colorScheme.onPrimary
                    locked -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(if (locked) 18.dp else 24.dp)
            )
        }
    }
}

@Composable
private fun NumberBox(
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(10.dp)),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize().padding(horizontal = 8.dp), contentAlignment = Alignment.Center) { inner() }
        }
    )
}

private fun formatElapsed(totalSeconds: Long): String {
    val s = totalSeconds.coerceAtLeast(0)
    val hours = TimeUnit.SECONDS.toHours(s)
    val minutes = (s / 60) % 60
    val seconds = s % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%02d:%02d".format(minutes, seconds)
}

/** Shows, live, whether this workout will earn points. */
@Composable
private fun PointsChecklist(workingDone: Int, elapsedMs: Long, earnsPoints: Boolean, modifier: Modifier = Modifier) {
    val needSets = PointsCalculator.MIN_COMPLETED_WORKING_SETS
    val needMinutes = (PointsCalculator.MIN_WORKOUT_DURATION_MS / 60_000L).toInt()
    val minutes = (elapsedMs / 60_000L).toInt()
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (earnsPoints) primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = if (earnsPoints) primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(10.dp))
        if (earnsPoints) {
            Text("This workout will earn points", style = MaterialTheme.typography.labelLarge, color = primary)
        } else {
            Text("Points:", style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(10.dp))
            Requirement("${workingDone.coerceAtMost(needSets)}/$needSets sets", workingDone >= needSets)
            Spacer(Modifier.width(12.dp))
            Requirement("${minutes.coerceAtMost(needMinutes)}/$needMinutes min", minutes >= needMinutes)
        }
    }
}

@Composable
private fun Requirement(label: String, met: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (met) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (met) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = if (met) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private val WorkoutTour = CoachTour(
    id = "workout",
    steps = listOf(
        CoachStep(
            "wo_set",
            "Log each set",
            "Enter the weight and reps, then tap the check when the set is done. A rest timer starts, and the next set unlocks when you end it."
        ),
        CoachStep(
            "wo_points",
            "Earn points",
            "A workout earns points once it lasts 10 minutes and has 3 completed working sets. This bar shows your progress."
        ),
        CoachStep(
            "wo_finish",
            "Finish up",
            "Tap Finish workout to save it and collect your points."
        )
    )
)
