package com.sixeven.liftlog.ui.progress

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.domain.body.BmiCategory
import com.sixeven.liftlog.domain.body.BodyMetrics
import com.sixeven.liftlog.domain.body.WaistRisk
import com.sixeven.liftlog.ui.components.EmptyState
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.Pill
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.components.SectionTitle
import com.sixeven.liftlog.ui.components.SecondaryButton
import com.sixeven.liftlog.ui.components.SegmentedTabs
import com.sixeven.liftlog.ui.components.TrendChart
import com.sixeven.liftlog.ui.components.formatWeight
import com.sixeven.liftlog.ui.components.formatWeightChange
import com.sixeven.liftlog.ui.components.rankColor
import com.sixeven.liftlog.ui.components.weightIn
import com.sixeven.liftlog.ui.theme.LiftColors
import java.text.SimpleDateFormat
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

private val ProgressTabs = listOf("Overview", "Strength", "Body")

/** Accent for everything about the body: weight, BMI and waist. */
private val BodyAccent = LiftColors.Aqua

@Composable
fun ProgressScreen(
    onEditBody: () -> Unit = {},
    initialTab: Int = 0,
    viewModel: ProgressViewModel = hiltViewModel()
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    if (state.isLoading || state.rank == null) {
        LoadingState()
        return
    }
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    var showLogSheet by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Text("Progress", style = MaterialTheme.typography.headlineMedium) }
        item { SegmentedTabs(ProgressTabs, tab, { tab = it }) }
        when (tab) {
            0 -> overviewTab(state)
            1 -> strengthTab(state)
            else -> bodyTab(state, onLog = { showLogSheet = true }, onEditBody = onEditBody, onDelete = viewModel::deleteMeasurement)
        }
    }

    if (showLogSheet) {
        LogWeightSheet(
            unit = state.unit,
            initialKg = state.body.latestKg,
            error = state.error,
            onDismiss = {
                showLogSheet = false
                viewModel.clearError()
            },
            onSave = { weight, waist ->
                viewModel.logWeight(weight, waist)
                showLogSheet = false
            }
        )
    }
}

// ---------------------------------------------------------------- Overview

private fun LazyListScope.overviewTab(state: ProgressUiState) {
    val rank = checkNotNull(state.rank)
    item {
        val tierColor = rankColor(rank.currentTier.colorHex)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge)
                .background(Brush.linearGradient(listOf(tierColor.copy(alpha = 0.30f), MaterialTheme.colorScheme.surface)))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(tierColor),
                        contentAlignment = Alignment.Center
                    ) { Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color(0xFF111111)) }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("CURRENT RANK", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(rank.currentTier.name, style = MaterialTheme.typography.headlineMedium)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("${rank.totalPoints}", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    Text(" pts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                rank.nextTier?.let { next ->
                    LinearProgressIndicator(
                        progress = { rank.fractionToNextTier },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = rankColor(next.colorHex),
                        trackColor = Color.White.copy(alpha = 0.08f),
                        drawStopIndicator = {}
                    )
                    Text(
                        "${rank.pointsIntoCurrentTier} / ${rank.pointsToNextTier} points to ${next.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } ?: Text("Top rank reached. Legendary!", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("${state.totalWorkouts}", "Workouts", Icons.Filled.FitnessCenter, LiftColors.Lime, Modifier.weight(1f))
            StatTile("${state.currentWeekWorkouts}/${state.weeklyGoal}", "This week", Icons.Filled.CalendarMonth, LiftColors.Aqua, Modifier.weight(1f))
            StatTile("${state.goalWeekStreak}", "Week streak", Icons.Filled.LocalFireDepartment, LiftColors.Ember, Modifier.weight(1f))
        }
    }
    item {
        LiftCard {
            Text("Last 8 weeks", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            WeeklyBars(state.weeklyActivity, state.weeklyGoal)
        }
    }
    item { SectionTitle("Rank ladder", Modifier.padding(top = 8.dp)) }
    item {
        LiftCard {
            rank.ladder.forEach { tier ->
                val color = rankColor(tier.tier.colorHex)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(if (tier.isUnlocked) color else color.copy(alpha = 0.25f))
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        tier.tier.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (tier.isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (tier.isCurrent) {
                        Pill("You", color = color)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        "%,d+".format(tier.tier.minPoints),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
    item { SectionTitle("Points history", Modifier.padding(top = 8.dp)) }
    if (state.ledger.isEmpty()) {
        item {
            Text(
                "Points earned from eligible workouts will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        items(state.pointsHistory, key = { it.workoutId ?: "unlinked:${it.createdAt}" }) { group ->
            PointsEntryCard(group)
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    LiftCard(modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun WeeklyBars(weeks: List<WeeklyActivity>, goal: Int) {
    val max = (weeks.maxOfOrNull { it.workoutCount } ?: 0).coerceAtLeast(goal).coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().height(120.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        weeks.forEachIndexed { index, week ->
            val metGoal = week.workoutCount >= goal
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (week.workoutCount > 0) "${week.workoutCount}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((80f * week.workoutCount / max).coerceAtLeast(4f).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                metGoal -> LiftColors.Lime
                                week.workoutCount > 0 -> LiftColors.Lime.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (index == weeks.lastIndex) "Now" else week.weekStart.format(DateTimeFormatter.ofPattern("d/M")),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PointsEntryCard(group: PointsHistoryGroup) {
    LiftCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Workout · ${formatDate(group.createdAt)}", style = MaterialTheme.typography.titleMedium)
            group.entries.forEach { entry ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(entry.description, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("+${entry.amount}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Strength

private fun LazyListScope.strengthTab(state: ProgressUiState) {
    if (state.strength.isEmpty()) {
        item {
            EmptyState(
                Icons.AutoMirrored.Filled.ShowChart,
                "No lifts yet",
                "Finish a workout with weighted sets to see your strength here."
            )
        }
        return
    }
    item {
        Text(
            "Your estimated max is what you could likely lift for one rep, worked out from your best sets.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    items(state.strength, key = { it.slug }) { summary -> StrengthCard(summary, state.unit) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StrengthCard(summary: StrengthSummary, unit: WeightUnit) {
    LiftCard {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(summary.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${summary.sessions} ${if (summary.sessions == 1) "session" else "sessions"} · last ${formatDate(summary.lastTrainedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    summary.bestEstimatedMaxKg?.let { formatWeight(it, unit, 0) } ?: "–",
                    style = MaterialTheme.typography.headlineSmall,
                    color = LiftColors.Lime
                )
                Text("est. max", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        summary.monthChangeKg?.let { change ->
            Spacer(Modifier.height(6.dp))
            Pill(
                "${formatWeightChange(change, unit)} this month",
                color = if (change > 0.05) LiftColors.Lime else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (summary.history.size >= 2) {
            Spacer(Modifier.height(10.dp))
            TrendChart(
                values = summary.history.map { weightIn(unit, it) },
                color = LiftColors.Lime,
                modifier = Modifier.fillMaxWidth().height(72.dp)
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("BEST SETS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            summary.repMaxes.forEach { (reps, kg) ->
                Column(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(formatWeight(kg, unit), style = MaterialTheme.typography.labelLarge)
                    Text(
                        if (reps == 1) "1 rep" else "$reps reps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Body

private fun LazyListScope.bodyTab(
    state: ProgressUiState,
    onLog: () -> Unit,
    onEditBody: () -> Unit,
    onDelete: (String) -> Unit
) {
    val body = state.body
    val unit = state.unit
    item { WeightHero(body, unit, onLog) }
    if (body.trend.size >= 2) {
        item {
            LiftCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Weight trend", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Legend(BodyAccent, "Trend")
                    Spacer(Modifier.width(10.dp))
                    Legend(BodyAccent.copy(alpha = 0.4f), "Weigh-ins")
                }
                Spacer(Modifier.height(10.dp))
                TrendChart(
                    values = body.trend.map { weightIn(unit, it.trendKg) },
                    dots = body.trend.map { weightIn(unit, it.weightKg) },
                    color = BodyAccent,
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "The trend smooths out daily changes from water and food.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    item { GoalWeightCard(body, unit, onEditBody) }
    item { BmiCard(body, unit, onEditBody) }
    item { WaistCard(body) }
    if (body.entries.isNotEmpty()) {
        item { SectionTitle("Weigh-ins", Modifier.padding(top = 8.dp)) }
        items(body.entries.take(MAX_LISTED_ENTRIES), key = { it.id }) { entry ->
            LiftCard(contentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(formatWeight(entry.weightKg, unit), style = MaterialTheme.typography.titleSmall)
                        Text(
                            formatDate(entry.recordedAt) + (entry.waistCm?.let { " · waist ${formatLength(it, unit)}" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDelete(entry.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete weigh-in", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightHero(body: BodyUiState, unit: WeightUnit, onLog: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(listOf(BodyAccent.copy(alpha = 0.26f), MaterialTheme.colorScheme.surface)))
            .padding(20.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.MonitorWeight, contentDescription = null, tint = BodyAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("BODY WEIGHT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (body.latestKg == null) {
                Text("Track your weight", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Weigh in once a day or a few times a week, ideally in the morning. LiftLog shows the trend.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(formatWeight(body.latestKg, unit), style = MaterialTheme.typography.displaySmall)
                val parts = buildList {
                    body.trendKg?.let { add("Trend ${formatWeight(it, unit)}") }
                    body.monthChangeKg?.let { add("${formatWeightChange(it, unit)} in 30 days") }
                }
                if (parts.isNotEmpty()) {
                    Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(6.dp))
            PrimaryButton(
                text = if (body.latestKg == null) "Log your weight" else "Log weight",
                onClick = onLog,
                icon = Icons.Filled.Add,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun GoalWeightCard(body: BodyUiState, unit: WeightUnit, onEditBody: () -> Unit) {
    val goal = body.goalKg
    val current = body.trendKg ?: body.latestKg
    val start = body.startKg
    LiftCard(onClick = onEditBody) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Flag, contentDescription = null, tint = LiftColors.Shoulders, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("Goal weight", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(
                goal?.let { formatWeight(it, unit) } ?: "Set goal",
                style = MaterialTheme.typography.titleMedium,
                color = if (goal == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
        if (goal != null && current != null && start != null) {
            val left = goal - current
            Spacer(Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { BodyMetrics.goalProgress(start, current, goal) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                color = LiftColors.Shoulders,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                drawStopIndicator = {}
            )
            Spacer(Modifier.height(8.dp))
            Text(
                when {
                    kotlin.math.abs(left) < 0.3 -> "You're at your goal. Nice work!"
                    left > 0 -> "${formatWeight(left, unit)} to gain"
                    else -> "${formatWeight(-left, unit)} to lose"
                } + " · started at ${formatWeight(start, unit)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else if (goal == null) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Set the weight you're working toward. It also sets your food targets.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BmiCard(body: BodyUiState, unit: WeightUnit, onEditBody: () -> Unit) {
    LiftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Height, contentDescription = null, tint = BodyAccent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("BMI", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            val bmi = body.bmi
            val category = body.bmiCategory
            if (bmi != null && category != null && body.isAdult) {
                Text(String.format(Locale.US, "%.1f", bmi), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.width(8.dp))
                Pill(category.title, color = category.color)
            }
        }
        val bmi = body.bmi
        val category = body.bmiCategory
        when {
            body.heightCm == null -> {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Add your height to see your BMI and a healthy weight range.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                SecondaryButton("Add height", onClick = onEditBody, contentColor = MaterialTheme.colorScheme.primary)
            }
            !body.isAdult -> {
                Spacer(Modifier.height(6.dp))
                Text(
                    "BMI categories are made for adults. Under 18, a doctor uses growth charts for your age instead.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            bmi == null || category == null -> {
                Spacer(Modifier.height(6.dp))
                Text(
                    "Log your weight to see your BMI.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> {
                Spacer(Modifier.height(14.dp))
                BmiScale(bmi)
                Spacer(Modifier.height(12.dp))
                Text(category.note, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(4.dp))
                body.healthyRangeKg?.let { range ->
                    Text(
                        "Healthy range for your height: ${formatWeight(range.start, unit, 0)} – ${formatWeight(range.endInclusive, unit, 0)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Uses the ranges for Asian adults. BMI can't tell muscle from fat, so muscular lifters can read high. Your waist and weight trend say more.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

/** Coloured bands for each BMI category with a marker at the user's BMI. */
@Composable
private fun BmiScale(bmi: Double) {
    val min = BodyMetrics.SCALE_MIN
    val max = BodyMetrics.SCALE_MAX
    val bounds = BmiCategory.entries.map { it.lowerBound.coerceAtLeast(min) } + max
    var widthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val fraction = ((bmi - min) / (max - min)).coerceIn(0.0, 1.0).toFloat()
    Column {
        Box(Modifier.fillMaxWidth().height(18.dp).onSizeChanged { widthPx = it.width }) {
            Row(
                Modifier.fillMaxWidth().height(10.dp).align(Alignment.Center).clip(CircleShape),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                BmiCategory.entries.forEachIndexed { i, category ->
                    val span = (bounds[i + 1] - bounds[i]).toFloat()
                    Box(Modifier.weight(span).fillMaxSize().background(category.color.copy(alpha = 0.75f)))
                }
            }
            val markerX = with(density) { (widthPx * fraction).toDp() } - 9.dp
            Box(
                Modifier
                    .offset(x = markerX.coerceAtLeast(0.dp))
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurface)
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(BmiCategory.of(bmi).color)
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(16.dp)) {
            BmiCategory.entries.drop(1).forEach { category ->
                val pos = ((category.lowerBound - min) / (max - min)).toFloat()
                val x = with(density) { (widthPx * pos).toDp() } - 16.dp
                Text(
                    category.lowerBound.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.offset(x = x).width(32.dp)
                )
            }
        }
    }
}

@Composable
private fun WaistCard(body: BodyUiState) {
    LiftCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Straighten, contentDescription = null, tint = BodyAccent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text("Waist to height", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            val ratio = body.waistRatio
            val risk = body.waistRisk
            if (ratio != null && risk != null) {
                Text(String.format(Locale.US, "%.2f", ratio), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.width(8.dp))
                Pill(risk.title, color = risk.color)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                body.waistRatio != null -> "Keeping your waist under half your height is a good sign of healthy body fat, even for muscular lifters."
                body.heightCm == null -> "Add your height, then your waist when you log weight, for a better read than BMI."
                else -> "Add your waist when you log your weight. Measure around your belly button, relaxed."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogWeightSheet(
    unit: WeightUnit,
    initialKg: Double?,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var weight by rememberSaveable {
        mutableStateOf(initialKg?.let { formatWeight(it, unit).substringBefore(' ') }.orEmpty())
    }
    var waist by rememberSaveable { mutableStateOf("") }
    val lengthUnit = if (unit == WeightUnit.LB) "in" else "cm"
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 20.dp).navigationBarsPadding().imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Log today's weight", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = weight,
                onValueChange = { weight = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(6) },
                label = { Text("Weight") },
                suffix = { Text(unit.name.lowercase()) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = waist,
                onValueChange = { waist = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(5) },
                label = { Text("Waist (optional)") },
                suffix = { Text(lengthUnit) },
                supportingText = { Text("Around your belly button, relaxed") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Text(
                "Logging again today replaces today's entry.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PrimaryButton("Save", onClick = { onSave(weight, waist) }, enabled = weight.isNotBlank(), modifier = Modifier.fillMaxWidth())
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Cancel") }
        }
    }
}

// ---------------------------------------------------------------- Rank up

@Composable
fun RankUpScreen(rankName: String, onContinue: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "rankGlow")
    val glow by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "glow"
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.radialGradient(listOf(LiftColors.Lime.copy(alpha = 0.25f), MaterialTheme.colorScheme.background)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .size(140.dp)
                    .scale(glow)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(LiftColors.Lime, LiftColors.Aqua))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(72.dp))
            }
            Text("RANK UP!", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(rankName, style = MaterialTheme.typography.displaySmall)
            Text(
                "Your training is paying off. Keep stacking those sessions.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Continue", onClick = onContinue, modifier = Modifier.fillMaxWidth())
        }
    }
}

private const val MAX_LISTED_ENTRIES = 12

private fun formatDate(timestamp: Long): String =
    SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestamp))

private fun formatLength(cm: Double, unit: WeightUnit): String =
    if (unit == WeightUnit.LB) String.format(Locale.US, "%.1f in", cm / 2.54) else String.format(Locale.US, "%.0f cm", cm)

private val BmiCategory.color: Color
    get() = when (this) {
        BmiCategory.UNDERWEIGHT -> LiftColors.Legs
        BmiCategory.HEALTHY -> LiftColors.Cardio
        BmiCategory.OVERWEIGHT -> LiftColors.Shoulders
        BmiCategory.OBESE -> LiftColors.Ember
    }

private val WaistRisk.color: Color
    get() = when (this) {
        WaistRisk.HEALTHY -> LiftColors.Cardio
        WaistRisk.RAISED -> LiftColors.Shoulders
        WaistRisk.HIGH -> LiftColors.Ember
    }
