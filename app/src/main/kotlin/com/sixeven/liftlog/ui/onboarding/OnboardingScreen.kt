package com.sixeven.liftlog.ui.onboarding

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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.ImageLoader
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.ui.components.AvatarPicker

@Composable
fun OnboardingScreen(
    imageLoader: ImageLoader,
    onComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isComplete) {
        if (state.isComplete) onComplete()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Welcome to LiftLog", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Set up your local profile. Your workouts stay on this device.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = state.nickname,
            onValueChange = viewModel::updateNickname,
            label = { Text("Nickname") },
            supportingText = { Text("2–20 characters") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Choose an avatar", style = MaterialTheme.typography.titleMedium)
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
        state.error?.let { error ->
            Text(error, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = viewModel::saveProfile,
            enabled = !state.isSaving,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isSaving) {
                CircularProgressIndicator()
            } else {
                Text("Get started")
            }
        }
    }
}
