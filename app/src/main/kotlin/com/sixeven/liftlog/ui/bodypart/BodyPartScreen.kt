package com.sixeven.liftlog.ui.bodypart

import com.sixeven.liftlog.ui.theme.LiftColors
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sixeven.liftlog.ui.components.EmptyState
import com.sixeven.liftlog.ui.components.ExerciseThumb
import com.sixeven.liftlog.ui.components.LiftCard
import com.sixeven.liftlog.ui.components.LoadingState
import com.sixeven.liftlog.ui.components.Pill
import com.sixeven.liftlog.ui.components.accent
import com.sixeven.liftlog.ui.components.icon

@Composable
fun BodyPartScreen(
    onBack: () -> Unit,
    onOpenExercise: (String) -> Unit,
    viewModel: BodyPartViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accent = state.part.accent

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.38f), Color.Transparent)))
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column {
                    IconButton(
                        onClick = onBack,
                        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                    ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    Spacer(Modifier.height(16.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(accent),
                            contentAlignment = Alignment.Center
                        ) { Icon(state.part.icon, contentDescription = null, tint = LiftColors.OnAccent, modifier = Modifier.size(28.dp)) }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(state.part.title, style = MaterialTheme.typography.headlineLarge)
                            Text(
                                "${state.all.size} exercises",
                                style = MaterialTheme.typography.bodyMedium,
                                color = accent
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        state.part.tagline,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = viewModel::updateQuery,
                        placeholder = { Text("Search ${state.part.title.lowercase()} exercises") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = Color.Transparent,
                            focusedBorderColor = accent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (state.subMuscles.size > 1) {
            item {
                ChipRow(
                    options = state.subMuscles,
                    selected = state.selectedMuscle,
                    allLabel = "All ${state.part.title.lowercase()}",
                    accent = accent,
                    onSelect = viewModel::selectMuscle
                )
            }
        }
        if (state.equipment.size > 1) {
            item {
                ChipRow(
                    options = state.equipment,
                    selected = state.selectedEquipment,
                    allLabel = "Any equipment",
                    accent = accent,
                    onSelect = viewModel::selectEquipment
                )
            }
        }

        when {
            state.isLoading && state.all.isEmpty() -> item { LoadingState(Modifier.height(240.dp)) }
            state.error != null && state.all.isEmpty() -> item {
                EmptyState(
                    icon = Icons.Filled.CloudOff,
                    title = "You're offline",
                    message = state.error.orEmpty(),
                    actionLabel = "Try again",
                    onAction = { viewModel.refresh() }
                )
            }
            state.visible.isEmpty() -> item {
                EmptyState(
                    icon = Icons.Filled.SearchOff,
                    title = "No matches",
                    message = "Try a different filter or search term."
                )
            }
            else -> {
                item {
                    Text(
                        "Tap an exercise to preview it and pick your reps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }
                items(state.visible, key = { it.exercise.slug }) { item ->
                    ExerciseRow(
                        item = item,
                        accent = accent,
                        onClick = { onOpenExercise(item.exercise.slug) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
private fun ChipRow(
    options: List<String>,
    selected: String?,
    allLabel: String,
    accent: Color,
    onSelect: (String?) -> Unit
) {
    val colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = accent,
        selectedLabelColor = LiftColors.OnAccent,
        containerColor = MaterialTheme.colorScheme.surface
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                selected = selected == null,
                onClick = { onSelect(null) },
                label = { Text(allLabel) },
                colors = colors,
                border = null,
                shape = RoundedCornerShape(12.dp)
            )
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

@Composable
fun ExerciseRow(
    item: ExerciseRowItem,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiftCard(onClick = onClick, modifier = modifier.fillMaxWidth(), contentPadding = PaddingValues(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ExerciseThumb(item.thumbnail, accent, size = 76.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    item.exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOf(item.exercise.primaryMuscles.joinToString(), item.exercise.equipment)
                        .filter(String::isNotBlank)
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Pill(item.schemeLabel, color = accent)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
