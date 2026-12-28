package com.sixeven.liftlog.ui.workout

import com.sixeven.liftlog.ui.theme.illustrationFilter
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import com.sixeven.liftlog.data.model.TrainingGoal
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import coil3.compose.AsyncImage
import com.sixeven.liftlog.data.model.Routine
import com.sixeven.liftlog.domain.catalog.BodyPart
import com.sixeven.liftlog.ui.components.CoachStep
import com.sixeven.liftlog.ui.components.CoachTour
import com.sixeven.liftlog.ui.components.CoachTourTrigger
import com.sixeven.liftlog.ui.components.coachTarget
import com.sixeven.liftlog.ui.components.AvatarImage
import com.sixeven.liftlog.ui.components.EmptyState
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LiftTopBar
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.LocalImageLoader
import com.sixeven.liftlog.ui.components.Pill
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.components.SectionTitle
import com.sixeven.liftlog.ui.components.accent
import com.sixeven.liftlog.ui.components.icon
import com.sixeven.liftlog.ui.components.rankColor
import com.sixeven.liftlog.ui.theme.LiftColors
import java.time.LocalTime

@Composable
fun WorkoutHomeScreen(
    onOpenWorkout: (String) -> Unit,
    onOpenBodyPart: (BodyPart) -> Unit,
    onEditRoutine: (String) -> Unit,
    onCreateRoutine: () -> Unit,
    onBrowseExercises: () -> Unit,
    onSetGoal: () -> Unit,
    onOpenFood: () -> Unit = {},
    viewModel: WorkoutHomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var routinePendingDelete by remember { mutableStateOf<Routine?>(null) }

    LaunchedEffect(state.pendingWorkoutId) {
        state.pendingWorkoutId?.let { id ->
            viewModel.consumePendingWorkout()
            onOpenWorkout(id)
        }
    }

    routinePendingDelete?.let { routine ->
        AlertDialog(
            onDismissRequest = { routinePendingDelete = null },
            title = { Text("Delete \"${routine.name}\"?") },
            text = { Text("Your past workouts stay in history.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteRoutine(routine.id)
                    routinePendingDelete = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { routinePendingDelete = null }) { Text("Cancel") } }
        )
    }

    if (state.isLoading) {
        LoadingState()
        return
    }

    CoachTourTrigger(HomeTour)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        HomeHeader(state)
        Box(Modifier.coachTarget("home_weekly")) { WeeklyCard(state) }
        com.sixeven.liftlog.ui.food.TodayStrip(onOpenFood = onOpenFood)

        state.activeWorkoutId?.let { id ->
            ResumeBanner(onClick = { onOpenWorkout(id) })
        }

        val goal = state.profile?.trainingGoal
        if (goal == null) {
            SetGoalCard(onClick = onSetGoal)
        }

        SectionTitle(
            title = "Choose your focus",
            subtitle = goal?.let { "Goal: ${it.title}" } ?: "What are we training today?",
            action = {
                TextButton(onClick = onBrowseExercises) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("All")
                }
            }
        )

        state.catalogError?.takeIf { state.totalExercises == 0 }?.let { message ->
            LiftCard(border = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(12.dp))
                    Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::retryCatalog) { Text("Retry") }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Fat loss leans on cardio, so it leads the grid for that goal.
            val orderedParts = if (goal == TrainingGoal.LOSE_FAT) {
                state.bodyParts.sortedByDescending { it.part == BodyPart.CARDIO }
            } else {
                state.bodyParts
            }
            if (goal == TrainingGoal.LOSE_FAT) {
                GoalTip("Lift with short rests, then finish with 10 minutes of cardio.", goal)
            } else if (goal == TrainingGoal.STAY_FIT) {
                GoalTip("Mix a few lifts with cardio and core work for all-round fitness.", goal)
            }
            orderedParts.chunked(2).forEachIndexed { rowIndex, row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = if (rowIndex == 0) Modifier.coachTarget("home_focus") else Modifier
                ) {
                    row.forEach { card ->
                        BodyPartTile(
                            card = card,
                            loading = state.catalogLoading && state.totalExercises == 0,
                            onClick = { onOpenBodyPart(card.part) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickAction(
                icon = Icons.Filled.PlayArrow,
                title = "Empty workout",
                subtitle = "Log freestyle",
                color = LiftColors.Lime,
                onClick = {
                    val id = state.activeWorkoutId
                    if (id != null) onOpenWorkout(id) else viewModel.startEmptyWorkout()
                },
                modifier = Modifier.weight(1f)
            )
            QuickAction(
                icon = Icons.AutoMirrored.Filled.List,
                title = "Exercise library",
                subtitle = "${state.totalExercises} moves",
                color = LiftColors.Aqua,
                onClick = onBrowseExercises,
                modifier = Modifier.weight(1f)
            )
        }

        SectionTitle(
            title = "Your routines",
            subtitle = "Saved workouts you repeat",
            action = {
                TextButton(onClick = onCreateRoutine) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New")
                }
            }
        )
        if (state.routines.isEmpty()) {
            LiftCard(onClick = onCreateRoutine) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Create your first routine", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Save a go-to workout like Push Day or Leg Day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            state.routines.forEach { routine ->
                RoutineCard(
                    routine = routine,
                    onStart = { viewModel.startRoutine(routine.id) },
                    onEdit = { onEditRoutine(routine.id) },
                    onDelete = { routinePendingDelete = routine }
                )
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(12.dp))
    }
}

private fun greeting(): String = when (LocalTime.now().hour) {
    in 5..11 -> "Good morning"
    in 12..17 -> "Good afternoon"
    else -> "Good evening"
}

@Composable
private fun HomeHeader(state: WorkoutHomeUiState) {
    val tier = state.rankProgress?.currentTier
    Row(verticalAlignment = Alignment.CenterVertically) {
        AvatarImage(state.avatarImageSource, size = 52.dp, ringColor = rankColor(tier?.colorHex))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(greeting(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                state.profile?.nickname.orEmpty(),
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Pill(
            text = tier?.name ?: "Rookie",
            color = rankColor(tier?.colorHex),
            icon = Icons.Filled.EmojiEvents
        )
    }
}

@Composable
private fun WeeklyCard(state: WorkoutHomeUiState) {
    val goal = state.profile?.weeklyGoal ?: 3
    val done = state.weekWorkouts
    val rank = state.rankProgress
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(
                Brush.linearGradient(listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surface))
            )
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { (done.toFloat() / goal).coerceIn(0f, 1f) },
                    modifier = Modifier.size(84.dp),
                    strokeWidth = 9.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    strokeCap = StrokeCap.Round
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$done/$goal", style = MaterialTheme.typography.titleLarge)
                    Text("week", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    when {
                        done >= goal -> "Weekly goal smashed!"
                        done == 0 -> "Let's get this week started"
                        else -> "${goal - done} more to hit your goal"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    "${rank?.totalPoints ?: 0} points",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                rank?.nextTier?.let { next ->
                    LinearProgressIndicator(
                        progress = { rank.fractionToNextTier },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                        color = rankColor(next.colorHex),
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        drawStopIndicator = {}
                    )
                    Text(
                        "${(rank.pointsToNextTier - rank.pointsIntoCurrentTier).coerceAtLeast(0)} pts to ${next.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ResumeBanner(onClick: () -> Unit) {
    Surface(onClick = onClick, shape = MaterialTheme.shapes.large, color = Color.Transparent) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(LiftColors.Ember, Color(0xFFFF4F6D))))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Timer, contentDescription = null, tint = LiftColors.OnEmber)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Workout in progress", style = MaterialTheme.typography.titleMedium, color = LiftColors.OnEmber)
                Text("Tap to jump back in", style = MaterialTheme.typography.bodySmall, color = LiftColors.OnEmber.copy(alpha = 0.8f))
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = LiftColors.OnEmber)
        }
    }
}

@Composable
private fun BodyPartTile(
    card: BodyPartCard,
    loading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = card.part.accent
    Surface(
        onClick = onClick,
        modifier = modifier.height(168.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.32f), Color.Transparent)))
        ) {
            if (card.coverImage != null) {
                AsyncImage(
                    model = card.coverImage,
                    imageLoader = LocalImageLoader.current,
                    colorFilter = illustrationFilter,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    alpha = 0.75f,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(118.dp)
                        .padding(end = 4.dp, bottom = 4.dp)
                )
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(84.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
                        )
                    )
            )
            Column(Modifier.padding(14.dp)) {
                Box(
                    Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(card.part.icon, contentDescription = null, tint = LiftColors.OnAccent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.weight(1f))
                Text(card.part.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (loading) "Loading…" else "${card.exerciseCount} exercises",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuickAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiftCard(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleSmall)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RoutineCard(
    routine: Routine,
    onStart: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    LiftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(routine.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${routine.exercises.size} exercises · ${routine.exercises.sumOf { it.targetSets }} sets",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Edit routine") }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete routine", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (routine.exercises.isNotEmpty()) {
            Text(
                routine.exercises.joinToString(" · ") { it.exerciseName },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        routine.notes.takeIf(String::isNotBlank)?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            text = "Start routine",
            onClick = onStart,
            icon = Icons.Filled.PlayArrow,
            modifier = Modifier.fillMaxWidth()
        )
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

    Column(Modifier.fillMaxSize()) {
        LiftTopBar(
            title = if (state.id == null) "New routine" else "Edit routine",
            onBack = onDone
        )
        if (state.isLoading) {
            LoadingState()
            return@Column
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = state.name,
                    onValueChange = viewModel::updateName,
                    label = { Text("Routine name") },
                    placeholder = { Text("e.g. Push Day") },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                OutlinedTextField(
                    value = state.notes,
                    onValueChange = viewModel::updateNotes,
                    label = { Text("Notes (optional)") },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                SectionTitle(
                    title = "Exercises",
                    subtitle = "${state.exercises.size} added",
                    action = {
                        TextButton(onClick = { navController.navigate("exercisePicker/routine") }) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add")
                        }
                    }
                )
            }
            if (state.exercises.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Filled.FitnessCenter,
                        title = "No exercises yet",
                        message = "Add at least one exercise to this routine.",
                        actionLabel = "Add exercise",
                        onAction = { navController.navigate("exercisePicker/routine") }
                    )
                }
            }
            itemsIndexed(state.exercises, key = { _, it -> it.exerciseSlug }) { index, exercise ->
                LiftCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.width(28.dp)
                        )
                        Text(exercise.exerciseName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.removeExercise(exercise.exerciseSlug) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = exercise.targetSets.toString(),
                            onValueChange = { viewModel.updateTargetSets(exercise.exerciseSlug, it) },
                            label = { Text("Sets") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = exercise.targetReps.toString(),
                            onValueChange = { viewModel.updateTargetReps(exercise.exerciseSlug, it) },
                            label = { Text("Reps") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
            }
            PrimaryButton(
                text = "Save routine",
                onClick = viewModel::save,
                loading = state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SetGoalCard(onClick: () -> Unit) {
    LiftCard(onClick = onClick, border = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Set your training goal", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Get plans and rest times that fit what you train for.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun GoalTip(text: String, goal: TrainingGoal) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(goal.accent.copy(alpha = 0.12f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(goal.icon, contentDescription = null, tint = goal.accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

private val HomeTour = CoachTour(
    id = "home",
    steps = listOf(
        CoachStep(
            "home_weekly",
            "Your week at a glance",
            "Each valid workout counts toward your weekly goal and earns points to climb the ranks."
        ),
        CoachStep(
            "home_focus",
            "Pick what to train",
            "Tap a body part to browse its exercises, each with suggested sets and reps."
        ),
        CoachStep(
            "nav",
            "Everything else",
            "Food tracks your meals with tips for your goal, Progress has your strength, body and workout history, and Profile holds your settings."
        )
    )
)
