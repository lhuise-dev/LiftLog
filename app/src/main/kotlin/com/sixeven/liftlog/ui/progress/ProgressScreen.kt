package com.sixeven.liftlog.ui.progress

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.sixeven.liftlog.ui.components.EmptyState
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.Pill
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.components.SectionTitle
import com.sixeven.liftlog.ui.components.rankColor
import com.sixeven.liftlog.ui.theme.LiftColors
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sixeven.liftlog.data.model.PersonalRecord
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.domain.points.PersonalRecordType
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import java.text.SimpleDateFormat
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@Composable
fun ProgressScreen(viewModel: ProgressViewModel = hiltViewModel()) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    if (state.isLoading || state.rank == null) {
        LoadingState()
        return
    }
    val rank = state.rank
    val tierColor = rankColor(rank.currentTier.colorHex)
    LazyColumn(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Progress", style = MaterialTheme.typography.headlineMedium)
        }
        item {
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
        item { SectionTitle("Exercise trends", Modifier.padding(top = 8.dp)) }
        if (state.exerciseProgress.isEmpty()) {
            item {
                EmptyState(Icons.AutoMirrored.Filled.ShowChart, "No trends yet", "Complete working sets to see how your lifts improve.")
            }
        } else {
            items(state.exerciseProgress, key = { it.slug }) { exercise ->
                ExerciseProgressCard(exercise, state.unit)
            }
        }
        item { SectionTitle("Personal records", Modifier.padding(top = 8.dp)) }
        if (state.records.isEmpty()) {
            item {
                EmptyState(Icons.Filled.Star, "No records yet", "Complete workouts to set your first personal record.")
            }
        } else {
            items(state.records, key = { "${it.exerciseSlug}:${it.type}" }) { record ->
                PersonalRecordCard(record, state.unit)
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
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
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
private fun PersonalRecordCard(record: PersonalRecord, unit: WeightUnit) {
    LiftCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(record.exerciseName, style = MaterialTheme.typography.titleMedium)
            Text(record.type.displayName)
            val value = when (record.type) {
                PersonalRecordType.MAX_REPS ->
                    "${record.value.toInt()} reps"
                PersonalRecordType.MAX_WEIGHT,
                PersonalRecordType.EST_1RM ->
                    "${"%.1f".format(Locale.getDefault(), record.value * weightFactor(unit))} " +
                        unit.name.lowercase()
                PersonalRecordType.VOLUME ->
                    "${"%.1f".format(Locale.getDefault(), record.value * weightFactor(unit))} " +
                        "${unit.name.lowercase()} volume"
            }
            Text(value)
            Text(formatTimestamp(record.achievedAt), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PointsEntryCard(group: PointsHistoryGroup) {
    LiftCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Workout · ${formatTimestamp(group.createdAt)}",
                style = MaterialTheme.typography.titleMedium
            )
            group.entries.forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(entry.description, modifier = Modifier.weight(1f))
                    Text("+${entry.amount}")
                }
            }
        }
    }
}

@Composable
private fun ExerciseProgressCard(exercise: ExerciseProgress, unit: WeightUnit) {
    val convert = weightFactor(unit)
    LiftCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(exercise.name, style = MaterialTheme.typography.titleMedium)
            Text("Max weight (${unit.name.lowercase()})")
            ProgressLineChart(
                exercise.points.map { it.maxWeightKg * convert },
                Modifier.fillMaxWidth().height(120.dp)
            )
            Text("Estimated 1RM (${unit.name.lowercase()})")
            ProgressLineChart(
                exercise.points.map { it.estimatedOneRepMaxKg * convert },
                Modifier.fillMaxWidth().height(120.dp)
            )
            Text("Session volume (${unit.name.lowercase()} × reps)")
            ProgressLineChart(
                exercise.points.map { it.volumeKg * convert },
                Modifier.fillMaxWidth().height(120.dp)
            )
        }
    }
}

@Composable
private fun ProgressLineChart(values: List<Double>, modifier: Modifier = Modifier) {
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(values) {
        modelProducer.runTransaction {
            lineSeries {
                series(x = values.indices.map { it.toDouble() }, y = values)
            }
        }
    }
    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(),
            startAxis = VerticalAxis.rememberStart(),
            bottomAxis = HorizontalAxis.rememberBottom()
        ),
        modelProducer = modelProducer,
        modifier = modifier
    )
}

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
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Continue", onClick = onContinue, modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun formatTimestamp(timestamp: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestamp))

private val PersonalRecordType.displayName: String
    get() = when (this) {
        PersonalRecordType.MAX_WEIGHT -> "Heaviest weight"
        PersonalRecordType.EST_1RM -> "Estimated 1RM"
        PersonalRecordType.MAX_REPS -> "Most reps"
        PersonalRecordType.VOLUME -> "Best volume"
    }

private const val KG_TO_LB = 2.2046226218

private fun weightFactor(unit: WeightUnit): Double =
    if (unit == WeightUnit.LB) KG_TO_LB else 1.0
