package com.sixeven.liftlog.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.sixeven.liftlog.data.model.ExperienceLevel
import com.sixeven.liftlog.data.model.TrainingGoal
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.ui.components.accent
import com.sixeven.liftlog.ui.components.icon
import com.sixeven.liftlog.domain.profile.NicknameValidator
import com.sixeven.liftlog.ui.components.AvatarImage
import com.sixeven.liftlog.ui.components.AvatarPicker
import com.sixeven.liftlog.ui.components.BodySizeFields
import com.sixeven.liftlog.ui.components.GoalWeightField
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.theme.LiftColors

private const val STEPS = 7

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableIntStateOf(0) }
    var nicknameError by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(state.isComplete) {
        if (state.isComplete) onComplete()
    }
    BackHandler(enabled = step > 0) { step -= 1 }

    val selectedAvatar = state.avatarPresets.firstOrNull { it.id == state.avatarId }

    fun next() {
        when (step) {
            0 -> if (NicknameValidator.normalize(state.nickname) == null) {
                nicknameError = "Use 2 to 20 characters."
            } else {
                nicknameError = null
                step = 1
            }
            5 -> if (viewModel.validateBodySize()) step = 6
            in 1 until STEPS - 1 -> step += 1
            else -> viewModel.saveProfile()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to LiftColors.Lime.copy(alpha = 0.10f),
                    0.45f to MaterialTheme.colorScheme.background
                )
            )
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(36.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.size(10.dp))
                Text("LiftLog", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (step > 0) {
                    TextButton(onClick = { step -= 1 }) { Text("Back") }
                }
            }
            Spacer(Modifier.height(20.dp))
            StepIndicator(step)
            Spacer(Modifier.height(28.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally { it / 3 * dir } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 3 * dir } + fadeOut())
                },
                label = "onboardingStep",
                modifier = Modifier.weight(1f)
            ) { current ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (current) {
                        0 -> {
                            StepHeading("Step 1 of $STEPS", "What should your gym buddies call you?")
                            OutlinedTextField(
                                value = state.nickname,
                                onValueChange = {
                                    nicknameError = null
                                    viewModel.updateNickname(it)
                                },
                                placeholder = { Text("Your nickname") },
                                supportingText = {
                                    Text(nicknameError ?: "${state.nickname.trim().length}/20 characters")
                                },
                                isError = nicknameError != null,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.titleLarge,
                                shape = MaterialTheme.shapes.medium,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next
                                ),
                                keyboardActions = KeyboardActions(onNext = { next() }),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                "Your profile and workouts stay on this device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        1 -> {
                            StepHeading("Step 2 of $STEPS", "Pick your avatar")
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.large)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarImage(selectedAvatar?.imageSource, size = 64.dp, ringColor = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.size(14.dp))
                                Column {
                                    Text(state.nickname.trim(), style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "${selectedAvatar?.name ?: ""} · Rookie rank",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            AvatarPicker(
                                selectedAvatarId = state.avatarId,
                                avatars = state.avatarPresets,
                                onSelect = viewModel::selectAvatar
                            )
                        }
                        2 -> {
                            StepHeading("Step 3 of $STEPS", "What's your main goal?")
                            TrainingGoal.entries.forEach { goal ->
                                OptionCard(
                                    title = goal.title,
                                    subtitle = goal.description,
                                    selected = state.goal == goal,
                                    icon = goal.icon,
                                    iconColor = goal.accent,
                                    onClick = { viewModel.selectGoal(goal) }
                                )
                            }
                            Text(
                                "Plans, rest times and suggestions follow your goal. Bulking up or slimming down " +
                                    "mostly comes down to how much you eat; training decides what you build.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        3 -> {
                            StepHeading("Step 4 of $STEPS", "How much have you trained?")
                            ExperienceLevel.entries.forEach { level ->
                                OptionCard(
                                    title = level.title,
                                    subtitle = level.description,
                                    selected = state.experience == level,
                                    onClick = { viewModel.selectExperience(level) }
                                )
                            }
                            Text(
                                "This sets how many sets each plan suggests. You can change it any time in your profile.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        4 -> {
                            StepHeading("Step 5 of $STEPS", "How do you measure weight?")
                            WeightUnit.entries.forEach { unit ->
                                OptionCard(
                                    title = if (unit == WeightUnit.KG) "Kilograms" else "Pounds",
                                    subtitle = if (unit == WeightUnit.KG) "kg · Used in most gyms worldwide" else "lb · Common in the US",
                                    selected = state.unit == unit,
                                    onClick = { viewModel.selectUnit(unit) }
                                )
                            }
                            Text(
                                "You can change this any time in your profile.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        5 -> {
                            StepHeading("Step 6 of $STEPS", "Your body")
                            Text(
                                "Optional. Your height and weight give you a BMI and a starting point to track.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            BodySizeFields(
                                unit = state.unit,
                                height = state.height,
                                onHeight = viewModel::updateHeight,
                                weight = state.weight,
                                onWeight = viewModel::updateWeight,
                                imperial = state.imperialLengths ?: (state.unit == WeightUnit.LB),
                                onImperial = viewModel::setImperialLengths
                            )
                        }
                        else -> {
                            StepHeading("Step 7 of $STEPS", "Your goal weight")
                            Text(
                                "Optional. The weight you're working toward. Later it sets how much the food coach suggests you eat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GoalWeightField(
                                unit = state.unit,
                                goalWeight = state.goalWeight,
                                onGoalWeight = viewModel::updateGoalWeight,
                                currentKg = viewModel.currentWeightKg(),
                                heightCm = viewModel.heightCm()
                            )
                        }
                    }
                    state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            }

            PrimaryButton(
                text = if (step < STEPS - 1) "Continue" else "Let's lift",
                onClick = ::next,
                loading = state.isSaving,
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                modifier = Modifier.fillMaxWidth()
            )
            if (step >= STEPS - 2) {
                TextButton(
                    onClick = {
                        if (step == STEPS - 2) {
                            viewModel.skipBodySize()
                            step = STEPS - 1
                        } else {
                            viewModel.skipGoalWeight()
                        }
                    },
                    enabled = !state.isSaving,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) { Text("Skip for now") }
                Spacer(Modifier.height(8.dp))
            } else {
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun StepIndicator(step: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        repeat(STEPS) { i ->
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (i <= step) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
            )
        }
    }
}

@Composable
private fun StepHeading(eyebrow: String, title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(eyebrow.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.headlineLarge)
    }
}

@Composable
private fun OptionCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    iconColor: Color = MaterialTheme.colorScheme.primary
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(if (selected) primary.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) primary else MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.large
            )
            .clickable(onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(iconColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor)
            }
            Spacer(Modifier.size(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (selected) Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = primary)
    }
}
