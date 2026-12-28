package com.sixeven.liftlog.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** One tooltip in a tour. [target] is a key registered with [coachTarget]; null centers the bubble. */
data class CoachStep(val target: String?, val title: String, val body: String)

data class CoachTour(val id: String, val steps: List<CoachStep>)

/**
 * Holds the on-screen positions of tip targets and the tour being shown.
 * [seen] is null until the stored list of finished tours has loaded.
 */
@Stable
class CoachMarkState(
    private val onTourSeen: (String) -> Unit,
    private val onReset: () -> Unit
) {
    internal val targets = mutableStateMapOf<String, Rect>()
    var seen by mutableStateOf<Set<String>?>(null)
    var activeTour by mutableStateOf<CoachTour?>(null)
        private set
    var stepIndex by mutableIntStateOf(0)
        private set

    fun start(tour: CoachTour) {
        if (activeTour != null) return
        stepIndex = 0
        activeTour = tour
    }

    fun next() {
        val tour = activeTour ?: return
        if (stepIndex < tour.steps.lastIndex) stepIndex++ else complete()
    }

    /** The user finished or skipped the tour: never show it again. */
    fun complete() {
        val tour = activeTour ?: return
        seen = seen.orEmpty() + tour.id
        onTourSeen(tour.id)
        cancel()
    }

    /** The screen went away mid-tour: hide it, and offer it again next time. */
    fun cancel() {
        activeTour = null
        stepIndex = 0
    }

    fun replayAll() {
        seen = emptySet()
        onReset()
    }
}

val LocalCoachMarks = staticCompositionLocalOf<CoachMarkState?> { null }

/** Registers this element as a spotlight target for tips. */
fun Modifier.coachTarget(key: String): Modifier = composed {
    val state = LocalCoachMarks.current
    if (state == null) {
        this
    } else {
        DisposableEffect(key) { onDispose { state.targets.remove(key) } }
        onGloballyPositioned { state.targets[key] = it.boundsInRoot() }
    }
}

/** Starts [tour] once, the first time this screen is shown with [enabled] true. */
@Composable
fun CoachTourTrigger(tour: CoachTour, enabled: Boolean = true) {
    val state = LocalCoachMarks.current ?: return
    val seen = state.seen
    LaunchedEffect(tour.id, enabled, seen) {
        if (!enabled || seen == null || tour.id in seen) return@LaunchedEffect
        delay(650) // let the screen's enter transition settle so targets are in place
        val firstTarget = tour.steps.firstOrNull()?.target
        var waited = 0
        while (firstTarget != null && state.targets[firstTarget] == null && waited < 3_000) {
            delay(100)
            waited += 100
        }
        state.start(tour)
    }
    DisposableEffect(tour.id) {
        onDispose { if (state.activeTour?.id == tour.id) state.cancel() }
    }
}

/** Draws the active tour above everything else. Place it last in a full-screen Box. */
@Composable
fun CoachMarkOverlay(state: CoachMarkState) {
    val tour = state.activeTour
    AnimatedVisibility(visible = tour != null, enter = fadeIn(), exit = fadeOut()) {
        val current = tour ?: return@AnimatedVisibility
        val step = current.steps[state.stepIndex.coerceIn(current.steps.indices)]
        val isLast = state.stepIndex >= current.steps.lastIndex
        BackHandler { state.complete() }

        val density = androidx.compose.ui.platform.LocalDensity.current
        val pad = with(density) { 8.dp.toPx() }
        val raw = step.target?.let { state.targets[it] }
            ?.takeIf { it.width > 0f && it.height > 0f }
            ?.let { Rect(it.left - pad, it.top - pad, it.right + pad, it.bottom + pad) }
        val spot by animateRectAsState(raw ?: Rect.Zero, label = "spotlight")
        val accent = MaterialTheme.colorScheme.primary

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(current.id) { detectTapGestures(onTap = { state.next() }) }
        ) {
            Canvas(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                drawRect(Color.Black.copy(alpha = 0.74f))
                if (raw != null) {
                    val radius = CornerRadius(22.dp.toPx())
                    drawRoundRect(
                        Color.Black,
                        topLeft = Offset(spot.left, spot.top),
                        size = Size(spot.width, spot.height),
                        cornerRadius = radius,
                        blendMode = BlendMode.Clear
                    )
                    drawRoundRect(
                        accent,
                        topLeft = Offset(spot.left, spot.top),
                        size = Size(spot.width, spot.height),
                        cornerRadius = radius,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
            }

            Layout(
                content = {
                    TipBubble(
                        step = step,
                        index = state.stepIndex,
                        count = current.steps.size,
                        isLast = isLast,
                        onSkip = state::complete,
                        onNext = state::next
                    )
                },
                modifier = Modifier.fillMaxSize()
            ) { measurables, constraints ->
                val margin = 20.dp.roundToPx()
                val gap = 14.dp.roundToPx()
                val bubble = measurables.first().measure(
                    Constraints(maxWidth = (constraints.maxWidth - margin * 2).coerceAtLeast(0))
                )
                layout(constraints.maxWidth, constraints.maxHeight) {
                    val maxY = (constraints.maxHeight - bubble.height - margin * 2).coerceAtLeast(margin * 2)
                    val y = when {
                        raw == null -> (constraints.maxHeight - bubble.height) / 2
                        raw.center.y > constraints.maxHeight / 2f -> raw.top.toInt() - gap - bubble.height
                        else -> raw.bottom.toInt() + gap
                    }.coerceIn(margin * 2, maxY)
                    bubble.place(margin, y)
                }
            }
        }
    }
}

@Composable
private fun TipBubble(
    step: CoachStep,
    index: Int,
    count: Int,
    isLast: Boolean,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 12.dp
    ) {
        Column(Modifier.padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 10.dp)) {
            Text(step.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(end = 8.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                step.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp)
            )
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (count > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        repeat(count) { i ->
                            Box(
                                Modifier
                                    .size(if (i == index) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (i == index) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (!isLast) {
                    TextButton(onClick = onSkip) {
                        Text("Skip", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.width(4.dp))
                }
                Button(
                    onClick = onNext,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text(if (isLast) "Got it" else "Next") }
            }
        }
    }
}
