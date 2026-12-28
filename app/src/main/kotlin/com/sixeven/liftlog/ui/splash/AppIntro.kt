package com.sixeven.liftlog.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sixeven.liftlog.ui.theme.LiftColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Size of the badge on the system launch screen, so the hand-off is seamless. */
private val StartBadge = 160.dp

/**
 * The opening animation. It starts as the system launch screen's lime bolt
 * badge, settles into the LiftLog wordmark, and calls [onFinished] once the
 * animation has played and [ready] is true (the app's data has loaded).
 */
@Composable
fun AppIntro(ready: Boolean, onFinished: () -> Unit) {
    val isReady by rememberUpdatedState(ready)
    val finish by rememberUpdatedState(onFinished)

    val badgeScale = remember { Animatable(1f) }
    val badgeLift = remember { Animatable(0f) }
    val boltTilt = remember { Animatable(0f) }
    val ripple = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            // 1. The badge settles from launch-screen size and lifts to make room for the name.
            launch { badgeScale.animateTo(0.6f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
            launch { badgeLift.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
            // 2. A charge ripple and a quick bolt "kick".
            launch {
                delay(120)
                ripple.animateTo(1f, tween(750, easing = LinearEasing))
            }
            launch {
                delay(160)
                boltTilt.animateTo(-14f, tween(120))
                boltTilt.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
            }
            // 3. Wordmark, then tagline.
            launch {
                delay(260)
                title.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            }
            launch {
                delay(480)
                tagline.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
            }
        }
        delay(250) // a short beat on the finished logo
        snapshotFlow { isReady }.first { it } // keep the intro up while data is still loading
        exit.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
        finish()
    }

    val lime = LiftColors.Lime
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .graphicsLayer {
                alpha = 1f - exit.value
                scaleX = 1f + exit.value * 0.06f
                scaleY = 1f + exit.value * 0.06f
            }
            .semantics { contentDescription = "LiftLog is starting" },
        contentAlignment = Alignment.Center
    ) {
        // Soft lime glow behind the logo.
        Box(
            Modifier
                .size(360.dp)
                .graphicsLayer { alpha = 0.55f * title.value }
                .background(
                    Brush.radialGradient(listOf(lime.copy(alpha = 0.16f), lime.copy(alpha = 0f)))
                )
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier
                    .size(StartBadge)
                    .graphicsLayer { translationY = -badgeLift.value * 28.dp.toPx() },
                contentAlignment = Alignment.Center
            ) {
                // Expanding ring that fades as it grows.
                Canvas(Modifier.size(StartBadge)) {
                    val progress = ripple.value
                    if (progress > 0f && progress < 1f) {
                        val base = size.minDimension / 2f * badgeScale.value
                        drawCircle(
                            color = lime.copy(alpha = (1f - progress) * 0.7f),
                            radius = base + progress * 70.dp.toPx(),
                            style = Stroke(width = (1f - progress) * 6.dp.toPx() + 1.dp.toPx())
                        )
                    }
                }
                Box(
                    Modifier
                        .size(StartBadge)
                        .graphicsLayer {
                            scaleX = badgeScale.value
                            scaleY = badgeScale.value
                        }
                        .clip(CircleShape)
                        .background(lime),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = LiftColors.OnLime,
                        modifier = Modifier
                            .size(StartBadge * 0.56f)
                            .graphicsLayer { rotationZ = boltTilt.value }
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "LiftLog",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = title.value
                        translationY = (1f - title.value) * 24.dp.toPx() - 28.dp.toPx()
                    }
            )
            Text(
                "Train. Log. Level up.",
                style = MaterialTheme.typography.titleMedium,
                color = lime,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = tagline.value
                        translationY = (1f - tagline.value) * 16.dp.toPx() - 24.dp.toPx()
                    }
            )
        }
    }
}
