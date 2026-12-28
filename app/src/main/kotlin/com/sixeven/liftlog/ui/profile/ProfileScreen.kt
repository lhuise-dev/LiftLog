package com.sixeven.liftlog.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.ui.components.AvatarPicker

@Composable
fun ProfileScreen(
    imageLoader: ImageLoader,
    onCredits: () -> Unit,
    onResetComplete: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.resetComplete) {
        if (state.resetComplete) onResetComplete()
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset all data?") },
            text = {
                Text("This permanently deletes your profile, workouts, routines, and progress from this device.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetAllData()
                    }
                ) { Text("Delete all data", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (state.isLoading) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Profile & settings", style = MaterialTheme.typography.headlineMedium)
        state.rankProgress?.let { progress ->
            Text(
                "${progress.currentTier.name} · ${progress.totalPoints} points",
                style = MaterialTheme.typography.titleLarge
            )
        }
        OutlinedTextField(
            value = state.nickname,
            onValueChange = viewModel::updateNickname,
            label = { Text("Nickname") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Avatar", style = MaterialTheme.typography.titleMedium)
        AvatarPicker(
            selectedAvatarId = state.avatarId,
            avatars = state.avatarPresets,
            imageLoader = imageLoader,
            onSelect = viewModel::selectAvatar
        )
        Text("Weight units", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            WeightUnit.values().forEach { unit ->
                if (state.unit == unit) {
                    Button(onClick = { viewModel.selectUnit(unit) }) { Text(unit.name) }
                } else {
                    OutlinedButton(onClick = { viewModel.selectUnit(unit) }) {
                        Text(unit.name)
                    }
                }
            }
        }
        OutlinedTextField(
            value = state.defaultRestSeconds.toString(),
            onValueChange = viewModel::updateRestSeconds,
            label = { Text("Default rest time (seconds)") },
            supportingText = { Text("0–600 seconds") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = state.weeklyGoal.toString(),
            onValueChange = viewModel::updateWeeklyGoal,
            label = { Text("Weekly workout goal") },
            supportingText = { Text("1–14 workouts") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = viewModel::save,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isSaving) CircularProgressIndicator() else Text("Save settings")
        }
        TextButton(onClick = onCredits, modifier = Modifier.fillMaxWidth()) {
            Text("Credits")
        }
        Spacer(Modifier.height(8.dp))
        Text("Data", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(
            onClick = { showResetDialog = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset all data", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun CreditsScreen(onBack: () -> Unit) {
    val uriHandler = LocalUriHandler.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Credits", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Exercise illustrations",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
        Text("Workout Guide by Bryl Lim, expanded from original pose artwork by Everkinetic.")
        Text("Illustrations are licensed under CC BY-SA 4.0. The supplied artwork is used without modification.")
        TextButton(onClick = {
            uriHandler.openUri("https://creativecommons.org/licenses/by-sa/4.0/")
        }) {
            Text("Creative Commons Attribution-ShareAlike 4.0")
        }
        TextButton(onClick = {
            uriHandler.openUri("https://github.com/bryllim/workout-guide")
        }) {
            Text("Workout Guide source repository")
        }
        TextButton(onClick = {
            uriHandler.openUri("https://github.com/everkinetic/data")
        }) {
            Text("Everkinetic source repository")
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back to profile")
        }
    }
}
