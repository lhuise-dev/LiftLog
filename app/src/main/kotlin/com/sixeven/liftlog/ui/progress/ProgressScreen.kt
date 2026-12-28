package com.sixeven.liftlog.ui.progress

import androidx.compose.foundation.layout.Arrangement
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
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Loading progress…")
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Progress", style = MaterialTheme.typography.headlineMedium)
                Text(state.rank.currentTier.name, style = MaterialTheme.typography.headlineSmall)
                Text("${state.rank.totalPoints} points")
                state.rank.nextTier?.let { next ->
                    LinearProgressIndicator(
                        progress = { state.rank.fractionToNextTier },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "${state.rank.pointsIntoCurrentTier} / ${state.rank.pointsToNextTier} " +
                            "points to ${next.name}"
                    )
                } ?: Text("Top rank reached")
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Training", style = MaterialTheme.typography.titleLarge)
                    Text("${state.totalWorkouts} workouts completed")
                    Text(
                        "This week: ${state.currentWeekWorkouts} / ${state.weeklyGoal} workouts"
                    )
                    Text("Goal streak: ${state.goalWeekStreak} weeks")
                    state.weeklyActivity.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(week.weekStart.format(DateTimeFormatter.ofPattern("MMM d")))
                            Text("${week.workoutCount} workouts")
                        }
                    }
                }
            }
        }
        item { Text("Exercise trends", style = MaterialTheme.typography.titleLarge) }
        if (state.exerciseProgress.isEmpty()) {
            item { Text("Log completed working sets to see exercise trends.") }
        } else {
            items(state.exerciseProgress, key = { it.slug }) { exercise ->
                ExerciseProgressCard(exercise, state.unit)
            }
        }
        item {
            Text("Rank ladder", style = MaterialTheme.typography.titleLarge)
        }
        items(state.rank.ladder, key = { it.tier.id }) { rank ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        buildString {
                            append(rank.tier.name)
                            if (rank.isCurrent) append(" · Current")
                            else if (rank.isUnlocked) append(" · Reached")
                        }
                    )
                    Text("${rank.tier.minPoints}+ points")
                }
            }
        }
        item { Text("Personal records", style = MaterialTheme.typography.titleLarge) }
        if (state.records.isEmpty()) {
            item { Text("Complete workouts to set your first personal record.") }
        } else {
            items(state.records, key = { "${it.exerciseSlug}:${it.type}" }) { record ->
                PersonalRecordCard(record, state.unit)
            }
        }
        item { Text("Points history", style = MaterialTheme.typography.titleLarge) }
        if (state.ledger.isEmpty()) {
            item { Text("Points earned from eligible workouts will appear here.") }
        } else {
            items(
                state.pointsHistory,
                key = { it.workoutId ?: "unlinked:${it.createdAt}" }
            ) { group ->
                PointsEntryCard(group)
            }
        }
    }
}

@Composable
private fun PersonalRecordCard(record: PersonalRecord, unit: WeightUnit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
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
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, androidx.compose.ui.Alignment.CenterVertically),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
    ) {
        Text("RANK UP!", style = MaterialTheme.typography.headlineMedium)
        Text(rankName, style = MaterialTheme.typography.displaySmall)
        Text("Your training is paying off.")
        androidx.compose.material3.Button(onClick = onContinue) { Text("Continue") }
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
