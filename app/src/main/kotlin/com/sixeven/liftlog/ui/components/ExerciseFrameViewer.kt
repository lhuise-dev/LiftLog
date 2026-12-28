package com.sixeven.liftlog.ui.components

import com.sixeven.liftlog.ui.theme.illustrationFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/** How long each movement frame stays on screen. Calm enough to follow the motion. */
private const val FRAME_MILLIS = 1700

private fun frameLabel(index: Int, count: Int): String = when (count) {
    3 -> listOf("start", "middle", "finish")[index]
    2 -> listOf("start", "finish")[index]
    else -> "step ${index + 1}"
}

/**
 * A minimal movement preview. Frames cross-fade at a calm pace with thin
 * progress segments on top. Tap to pause or resume; swipe to step.
 */
@Composable
fun ExerciseFrameViewer(
    frames: List<String>,
    contentDescription: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    var index by rememberSaveable(frames) { mutableIntStateOf(0) }
    var playing by rememberSaveable { mutableStateOf(true) }
    val progress = remember { Animatable(0f) }
    val count = frames.size

    LaunchedEffect(frames, playing, index) {
        progress.snapTo(0f)
        if (!playing || count < 2) return@LaunchedEffect
        progress.animateTo(1f, tween(FRAME_MILLIS, easing = LinearEasing))
        index = (index + 1) % count
    }

    fun step(delta: Int) {
        if (count == 0) return
        playing = false
        index = (index + delta + count) % count
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.15f)
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.22f), MaterialTheme.colorScheme.surface),
                    radius = 900f
                )
            )
            .pointerInput(count) {
                var drag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = { if (drag < -60f) step(1) else if (drag > 60f) step(-1) },
                    onHorizontalDrag = { _, amount -> drag += amount }
                )
            }
            .pointerInput(Unit) { detectTapGestures(onTap = { playing = !playing }) },
        contentAlignment = Alignment.Center
    ) {
        frames.forEachIndexed { i, source ->
            val alpha by animateFloatAsState(
                targetValue = if (i == index) 1f else 0f,
                animationSpec = tween(durationMillis = 450),
                label = "frameAlpha"
            )
            AsyncImage(
                model = source,
                imageLoader = LocalImageLoader.current,
                colorFilter = illustrationFilter,
                contentDescription = if (i == index) "$contentDescription, ${frameLabel(i, count)}" else null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 32.dp)
                    .graphicsLayer { this.alpha = alpha }
            )
        }

        if (count > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                repeat(count) { i ->
                    val fill = when {
                        i < index -> 1f
                        i == index -> if (playing) progress.value else 1f
                        else -> 0f
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fill)
                                .background(accent)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !playing && count > 1,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Paused, tap to play", tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }
    }
}
