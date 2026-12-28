package com.sixeven.liftlog.ui.food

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sixeven.liftlog.data.model.ActivityLevel
import com.sixeven.liftlog.data.model.Sex
import com.sixeven.liftlog.domain.body.BodyInput
import com.sixeven.liftlog.domain.food.CheckIn
import com.sixeven.liftlog.domain.food.CoachTip
import com.sixeven.liftlog.domain.food.FoodDirection
import com.sixeven.liftlog.domain.food.FoodEntry
import com.sixeven.liftlog.domain.food.Meal
import com.sixeven.liftlog.domain.food.NutritionTargets
import com.sixeven.liftlog.domain.food.TargetsResult
import com.sixeven.liftlog.domain.food.TipKind
import com.sixeven.liftlog.ui.body.BodyMeasurementsSheet
import com.sixeven.liftlog.ui.body.GoalWeightSheet
import com.sixeven.liftlog.ui.components.CalorieDetailsFields
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.components.SecondaryButton
import com.sixeven.liftlog.ui.components.formatWeight
import com.sixeven.liftlog.ui.theme.LiftColors
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun FoodScreen(
    onAddFood: (meal: Meal, epochDay: Long) -> Unit,
    viewModel: FoodViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showSetup by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<FoodEntry?>(null) }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }
    if (state.isLoading) {
        LoadingState()
        return
    }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Food", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                    DaySwitcher(state.day, viewModel::previousDay, viewModel::nextDay, viewModel::goToToday)
                }
            }
            item {
                when (val targets = state.targets) {
                    is TargetsResult.Ready -> TargetsCard(state, targets.targets, onAdjust = { showSetup = true })
                    is TargetsResult.NeedsInfo -> SetupCard(targets.missing, onSetup = { showSetup = true })
                    TargetsResult.UnderAge -> UnderAgeCard(state)
                    null -> Unit
                }
            }
            state.checkIn?.let { checkIn ->
                item { CheckInCard(checkIn, onApply = { viewModel.answerCheckIn(true) }, onKeep = { viewModel.answerCheckIn(false) }) }
            }
            items(state.tips, key = { it.kind.name }) { tip -> TipCard(tip, onAdd = viewModel::quickLog) }
            Meal.entries.forEach { meal ->
                item(key = meal.name) {
                    MealCard(
                        meal = meal,
                        entries = state.mealEntries(meal),
                        onAdd = { onAddFood(meal, state.day.toEpochDay()) },
                        onEdit = { editing = it }
                    )
                }
            }
            item {
                Text(
                    "Calorie and food values are estimates, not medical advice. If you have a health condition, are pregnant or have had an eating disorder, follow your doctor's or dietitian's advice.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(12.dp))
    }

    editing?.let { entry ->
        ServingSheet(
            food = entry.food,
            initialServings = entry.servings,
            initialMeal = entry.meal,
            confirmLabel = "Save",
            onConfirm = { servings, meal ->
                viewModel.updateEntry(entry, servings, meal)
                editing = null
            },
            onDelete = {
                viewModel.deleteEntry(entry)
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
    if (showSetup) {
        FoodSetupSheet(state = state, viewModel = viewModel, onDismiss = { showSetup = false })
    }
}

@Composable
private fun DaySwitcher(day: LocalDate, onPrevious: () -> Unit, onNext: () -> Unit, onToday: () -> Unit) {
    val today = LocalDate.now()
    Row(
        Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.surface),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous day") }
        Text(
            when (day) {
                today -> "Today"
                today.minusDays(1) -> "Yesterday"
                else -> day.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
            },
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clickable(enabled = day != today, onClick = onToday)
        )
        IconButton(onClick = onNext, enabled = day < today) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next day")
        }
    }
}

@Composable
private fun TargetsCard(state: FoodUiState, targets: NutritionTargets, onAdjust: () -> Unit) {
    LiftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CalorieRing(state.totals.kcal, targets.kcal)
            Spacer(Modifier.width(18.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MacroBar("Protein", state.totals.proteinG, targets.proteinG, ProteinColor)
                MacroBar("Carbs", state.totals.carbsG, targets.carbsG, CarbsColor)
                MacroBar("Fat", state.totals.fatG, targets.fatG, FatColor)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "${kcalText(state.totals.kcal)} of ${kcalText(targets.kcal.toDouble())} kcal",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    when (targets.direction) {
                        FoodDirection.LOSE -> "Goal: lose weight steadily"
                        FoodDirection.GAIN -> "Goal: gain weight, mostly muscle"
                        FoodDirection.MAINTAIN -> "Goal: keep your weight"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onAdjust) {
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Targets")
            }
        }
        val note = when {
            targets.lossBlocked -> "Your weight is already below the healthy range, so LiftLog won't set a calorie deficit."
            targets.floorApplied -> "Your target is at the safe minimum. Going lower isn't recommended without a doctor."
            else -> null
        }
        note?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = LiftColors.Shoulders)
        }
    }
}

@Composable
private fun SetupCard(missing: List<String>, onSetup: () -> Unit) {
    LiftCard(border = CaloriesColor.copy(alpha = 0.4f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Restaurant, contentDescription = null, tint = CaloriesColor)
            Spacer(Modifier.width(10.dp))
            Text("Set your daily targets", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Answer a few questions and LiftLog works out your calories and protein for your goal. Still needed: ${missing.joinToString(", ")}.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Set up targets", onClick = onSetup, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun UnderAgeCard(state: FoodUiState) {
    LiftCard {
        Text("Eat to grow and train", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(
            "Calorie targets are for adults. While you're still growing, eat regular meals with protein at each one, and you can still log food here. Today: ${kcalText(state.totals.kcal)} kcal, ${gramsText(state.totals.proteinG)} protein.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CheckInCard(checkIn: CheckIn, onApply: () -> Unit, onKeep: () -> Unit) {
    LiftCard(border = LiftColors.Aqua.copy(alpha = 0.45f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.EventRepeat, contentDescription = null, tint = LiftColors.Aqua)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("WEEKLY CHECK-IN", style = MaterialTheme.typography.labelSmall, color = LiftColors.Aqua)
                Text(checkIn.title, style = MaterialTheme.typography.titleMedium)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(checkIn.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        if (checkIn.adjustmentDelta == 0) {
            PrimaryButton("Got it", onClick = onKeep, modifier = Modifier.fillMaxWidth())
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton("Keep target", onClick = onKeep, modifier = Modifier.weight(1f))
                PrimaryButton(
                    (if (checkIn.adjustmentDelta > 0) "+" else "−") + "${kotlin.math.abs(checkIn.adjustmentDelta)} kcal",
                    onClick = onApply,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TipCard(tip: CoachTip, onAdd: (com.sixeven.liftlog.domain.food.FoodItem) -> Unit) {
    val accent = when (tip.kind) {
        TipKind.OVER -> LiftColors.Ember
        TipKind.ON_TRACK -> LiftColors.Cardio
        TipKind.PROTEIN -> ProteinColor
        else -> CaloriesColor
    }
    LiftCard(border = accent.copy(alpha = 0.35f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.TipsAndUpdates, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(tip.title, style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(4.dp))
        Text(tip.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (tip.suggestions.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(
                "TRY ONE OF THESE",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tip.suggestions.take(3).forEach { food -> SuggestionRow(food, accent, onAdd = { onAdd(food) }) }
            }
        }
    }
}

/** One suggested food: what it is, what it gives you, and a clear Add button. */
@Composable
private fun SuggestionRow(food: com.sixeven.liftlog.domain.food.FoodItem, accent: Color, onAdd: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onAdd)
            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(food.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                food.servingLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${kcalText(food.kcal)} kcal", style = MaterialTheme.typography.labelMedium)
                Text("  ·  ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${gramsText(food.proteinG)} protein", style = MaterialTheme.typography.labelMedium, color = ProteinColor)
            }
        }
        Spacer(Modifier.width(8.dp))
        Row(
            Modifier
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .clickable(onClick = onAdd)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add", style = MaterialTheme.typography.labelLarge, color = accent)
        }
    }
}

@Composable
private fun MealCard(meal: Meal, entries: List<FoodEntry>, onAdd: () -> Unit, onEdit: (FoodEntry) -> Unit) {
    LiftCard(contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)) {
        Row(Modifier.padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(meal.title, style = MaterialTheme.typography.titleMedium)
                if (entries.isNotEmpty()) {
                    Text(
                        "${kcalText(entries.sumOf { it.kcal })} kcal · ${gramsText(entries.sumOf { it.proteinG })} protein",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onAdd) {
                Box(
                    Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add to ${meal.title}", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        entries.forEach { entry ->
            FoodRow(entry.food, onClick = { onEdit(entry) }, servings = entry.servings)
        }
    }
}

/** Activity, age and sex, plus links to the body numbers the targets use. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodSetupSheet(state: FoodUiState, viewModel: FoodViewModel, onDismiss: () -> Unit) {
    val profile = state.profile
    var activity by rememberSaveable { mutableStateOf(profile?.activityLevel) }
    var age by rememberSaveable { mutableStateOf(BodyInput.ageText(profile?.birthYear)) }
    var sex by rememberSaveable { mutableStateOf<Sex?>(profile?.sex) }
    var showBody by rememberSaveable { mutableStateOf(false) }
    var showGoal by rememberSaveable { mutableStateOf(false) }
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
            Text("Your daily targets", style = MaterialTheme.typography.titleLarge)
            Text(
                "Worked out from your body, how active you are and your goal weight.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinkRow(
                "Height and weight",
                if (state.heightCm == null || state.latestWeightKg == null) "Add them"
                else "${Math.round(state.heightCm)} cm · ${formatWeight(state.latestWeightKg, state.unit)}",
                missing = state.heightCm == null || state.latestWeightKg == null,
                onClick = { showBody = true }
            )
            LinkRow(
                "Goal weight",
                profile?.goalWeightKg?.let { formatWeight(it, state.unit) } ?: "Optional, uses your training goal",
                missing = false,
                onClick = { showGoal = true }
            )
            Text("How active are you?", style = MaterialTheme.typography.titleSmall)
            ActivityLevel.entries.forEach { level ->
                val selected = activity == level
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface)
                        .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, MaterialTheme.shapes.medium)
                        .clickable { activity = level }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(level.title, style = MaterialTheme.typography.titleSmall)
                    Text(level.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text("Calorie estimates", style = MaterialTheme.typography.titleSmall)
            CalorieDetailsFields(age = age, onAge = { age = it }, sex = sex, onSex = { sex = it })
            PrimaryButton(
                "Save",
                onClick = { activity?.let { viewModel.saveSetup(it, age, sex, onDismiss) } },
                enabled = activity != null && age.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
            if ((profile?.calorieAdjustment ?: 0) != 0) {
                TextButton(onClick = viewModel::resetAdjustment, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    val adjustment = profile?.calorieAdjustment ?: 0
                    Text("Undo check-in changes (${if (adjustment > 0) "+" else "−"}${kotlin.math.abs(adjustment)} kcal)")
                }
            }
        }
    }
    if (showBody) BodyMeasurementsSheet(onDismiss = { showBody = false })
    if (showGoal) GoalWeightSheet(onDismiss = { showGoal = false })
}

@Composable
private fun LinkRow(title: String, value: String, missing: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (missing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
