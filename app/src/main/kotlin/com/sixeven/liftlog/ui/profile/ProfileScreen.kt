package com.sixeven.liftlog.ui.profile

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import com.sixeven.liftlog.data.model.ExperienceLevel
import com.sixeven.liftlog.data.model.TrainingGoal
import com.sixeven.liftlog.ui.components.accent
import com.sixeven.liftlog.ui.components.icon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import com.sixeven.liftlog.ui.components.LocalCoachMarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.ui.components.AvatarImage
import com.sixeven.liftlog.ui.components.AvatarPicker
import com.sixeven.liftlog.ui.components.CalorieDetailsFields
import com.sixeven.liftlog.ui.components.formatWeight
import com.sixeven.liftlog.ui.body.BodyMeasurementsSheet
import com.sixeven.liftlog.ui.body.GoalWeightSheet
import com.sixeven.liftlog.domain.body.BmiCategory
import com.sixeven.liftlog.domain.body.BodyInput
import com.sixeven.liftlog.domain.body.BodyMetrics
import com.sixeven.liftlog.ui.theme.LiftColors
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.size
import java.util.Locale
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LiftTopBar
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.Pill
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.components.SectionTitle
import com.sixeven.liftlog.ui.components.SegmentedTabs
import com.sixeven.liftlog.ui.components.Stepper
import com.sixeven.liftlog.ui.components.rankColor
import kotlinx.coroutines.delay

@Composable
fun ProfileScreen(
    onCredits: () -> Unit,
    onResetComplete: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }
    var showBodySheet by rememberSaveable { mutableStateOf(false) }
    var showGoalSheet by rememberSaveable { mutableStateOf(false) }
    if (showBodySheet) BodyMeasurementsSheet(onDismiss = { showBodySheet = false })
    if (showGoalSheet) GoalWeightSheet(onDismiss = { showGoalSheet = false })

    LaunchedEffect(state.resetComplete) {
        if (state.resetComplete) onResetComplete()
    }
    LaunchedEffect(state.savedConfirmation) {
        if (state.savedConfirmation) {
            delay(2_500)
            viewModel.consumeSavedConfirmation()
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            icon = { Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Reset all data?") },
            text = { Text("This permanently deletes your profile, workouts, routines, and progress from this device.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    viewModel.resetAllData()
                }) { Text("Delete everything", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showResetDialog = false }) { Text("Cancel") } }
        )
    }

    if (state.isLoading) {
        LoadingState()
        return
    }

    val avatar = state.avatarPresets.firstOrNull { it.id == state.avatarId }
    val rank = state.rankProgress
    val tierColor = rankColor(rank?.currentTier?.colorHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Spacer(Modifier.height(4.dp))
        Text("Profile", style = MaterialTheme.typography.headlineMedium)

        Box(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .background(Brush.linearGradient(listOf(tierColor.copy(alpha = 0.28f), MaterialTheme.colorScheme.surface)))
                .padding(20.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                AvatarImage(avatar?.imageSource, size = 92.dp, ringColor = tierColor)
                Spacer(Modifier.height(12.dp))
                Text(state.nickname.ifBlank { "Lifter" }, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Pill(rank?.currentTier?.name ?: "Rookie", color = tierColor, icon = Icons.Filled.EmojiEvents)
                rank?.let { progress ->
                    Spacer(Modifier.height(12.dp))
                    Text("${progress.totalPoints} points", style = MaterialTheme.typography.titleMedium)
                    progress.nextTier?.let { next ->
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { progress.fractionToNextTier },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                            color = rankColor(next.colorHex),
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            drawStopIndicator = {}
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${(progress.pointsToNextTier - progress.pointsIntoCurrentTier).coerceAtLeast(0)} points to ${next.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        SectionTitle("Your goal", subtitle = "Sets the plans and rest time suggested for you")
        LiftCard {
            TrainingGoal.entries.chunked(2).forEachIndexed { rowIndex, row ->
                if (rowIndex > 0) Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { goal ->
                        GoalTile(
                            goal = goal,
                            selected = state.goal == goal,
                            onClick = { viewModel.selectGoal(goal) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text("Experience", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp)
            ) {
                ExperienceLevel.entries.forEach { level ->
                    val selected = state.experience == level
                    Text(
                        level.short,
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { viewModel.selectExperience(level) }
                            .padding(vertical = 10.dp)
                    )
                }
            }
            (state.experience)?.let {
                Spacer(Modifier.height(8.dp))
                Text(it.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        SectionTitle("Goal weight", subtitle = "What you're working toward")
        SummaryRow(
            icon = Icons.Filled.Flag,
            tint = LiftColors.Shoulders,
            title = state.goalWeightKg?.let { formatWeight(it, state.unit) } ?: "Set a goal weight",
            subtitle = goalSubtitle(state),
            onClick = { showGoalSheet = true }
        )

        SectionTitle("Your body", subtitle = "Height and weight, for your BMI")
        SummaryRow(
            icon = Icons.Filled.MonitorWeight,
            tint = LiftColors.Aqua,
            title = if (state.heightCm == null && state.latestWeightKg == null) "Add height and weight"
            else listOfNotNull(
                state.heightCm?.let { heightLabel(it, state.imperialLengths) } ?: "No height",
                state.latestWeightKg?.let { formatWeight(it, state.unit) } ?: "no weight"
            ).joinToString(" · "),
            subtitle = bmiSubtitle(state),
            onClick = { showBodySheet = true }
        )

        SectionTitle("Identity")
        LiftCard {
            OutlinedTextField(
                value = state.nickname,
                onValueChange = viewModel::updateNickname,
                label = { Text("Nickname") },
                supportingText = { Text("2–20 characters") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Text("Avatar", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            AvatarPicker(
                selectedAvatarId = state.avatarId,
                avatars = state.avatarPresets,
                onSelect = viewModel::selectAvatar
            )
        }

        SectionTitle("Training")
        LiftCard {
            Text("Weight units", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(4.dp)
            ) {
                WeightUnit.entries.forEach { unit ->
                    val selected = state.unit == unit
                    Text(
                        if (unit == WeightUnit.KG) "Kilograms" else "Pounds",
                        style = MaterialTheme.typography.labelLarge,
                        textAlign = TextAlign.Center,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { viewModel.selectUnit(unit) }
                            .padding(vertical = 10.dp)
                    )
                }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stepper(
                    label = "Rest timer",
                    value = state.defaultRestSeconds,
                    onValueChange = { viewModel.updateRestSeconds(it.toString()) },
                    range = 0..600,
                    step = 15,
                    valueSuffix = "s"
                )
                Stepper(
                    label = "Weekly goal",
                    value = state.weeklyGoal,
                    onValueChange = { viewModel.updateWeeklyGoal(it.toString()) },
                    range = 1..14
                )
            }
        }

        SectionTitle("Calorie estimates", subtitle = "Only used to work out how much you need to eat")
        LiftCard {
            CalorieDetailsFields(
                age = state.age,
                onAge = viewModel::updateAge,
                sex = state.sex,
                onSex = viewModel::selectSex
            )
        }

        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        PrimaryButton(
            text = if (state.savedConfirmation) "Saved ✓" else "Save changes",
            onClick = viewModel::save,
            loading = state.isSaving,
            modifier = Modifier.fillMaxWidth()
        )

        SectionTitle("Appearance", subtitle = "Day or night look. Changes right away")
        SegmentedTabs(
            options = com.sixeven.liftlog.ui.theme.ThemeMode.entries.map { it.title },
            selected = state.themeMode.ordinal,
            onSelect = { viewModel.selectTheme(com.sixeven.liftlog.ui.theme.ThemeMode.entries[it]) }
        )

        val coachMarks = LocalCoachMarks.current
        var tipsReset by remember { mutableStateOf(false) }
        if (coachMarks != null) {
            LiftCard(onClick = { coachMarks.replayAll(); tipsReset = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.TipsAndUpdates, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Replay tips", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (tipsReset) "Tips will show again as you use the app" else "See the how-to guide again",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (tipsReset) Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        LiftCard(onClick = onCredits) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Credits & licenses", style = MaterialTheme.typography.titleSmall)
                    Text("Exercise artwork attribution", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        }

        LiftCard(
            onClick = { showResetDialog = true },
            border = MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Reset all data", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                    Text("Erase everything stored on this device", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun CreditsScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxSize()) {
        LiftTopBar(title = "Credits", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LiftCard {
                Text("Exercise illustrations", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Workout Guide by Bryl Lim, expanded from original pose artwork by Everkinetic.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Illustrations are licensed under CC BY-SA 4.0. The supplied artwork is used without modification.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            LinkRow("Creative Commons Attribution-ShareAlike 4.0") {
                uriHandler.openUri("https://creativecommons.org/licenses/by-sa/4.0/")
            }
            LinkRow("Workout Guide source repository") {
                uriHandler.openUri("https://github.com/bryllim/workout-guide")
            }
            LinkRow("Everkinetic source repository") {
                uriHandler.openUri("https://github.com/everkinetic/data")
            }
            LiftCard {
                Text("Avatars", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text("Athlete avatars are original LiftLog illustrations.", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** A tappable card that shows a saved value and opens its editor. */
@Composable
private fun SummaryRow(icon: ImageVector, tint: Color, title: String, subtitle: String?, onClick: () -> Unit) {
    LiftCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

private fun heightLabel(cm: Double, imperial: Boolean): String =
    if (imperial) BodyInput.toFeet(cm).let { (ft, inch) -> "$ft′$inch″" } else "${Math.round(cm)} cm"

private fun goalSubtitle(state: ProfileUiState): String {
    val goal = state.goalWeightKg ?: return "Sets your food targets later on"
    val current = state.latestWeightKg ?: return "Log your weight to track it"
    val change = goal - current
    return when {
        kotlin.math.abs(change) < 0.3 -> "You're at your goal"
        change > 0 -> "${formatWeight(change, state.unit)} to gain"
        else -> "${formatWeight(-change, state.unit)} to lose"
    }
}

private fun bmiSubtitle(state: ProfileUiState): String {
    val cm = state.heightCm
    val kg = state.latestWeightKg
    if (cm == null || kg == null) return if (cm == null) "Add your height to see your BMI" else "Add your weight to see your BMI"
    val bmi = BodyMetrics.bmi(kg, cm) ?: return ""
    return String.format(Locale.US, "BMI %.1f · %s", bmi, BmiCategory.of(bmi).title)
}

@Composable
private fun LinkRow(label: String, onClick: () -> Unit) {
    LiftCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun GoalTile(goal: TrainingGoal, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val color = goal.accent
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(if (selected) color.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) color else Color.Transparent,
                shape = MaterialTheme.shapes.medium
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Icon(goal.icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(8.dp))
        Text(goal.title, style = MaterialTheme.typography.titleSmall)
        Text(
            "Rest ${goal.defaultRestSeconds}s",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
