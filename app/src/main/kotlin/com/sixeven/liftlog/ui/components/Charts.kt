package com.sixeven.liftlog.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sixeven.liftlog.data.model.WeightUnit
import com.sixeven.liftlog.domain.strength.KG_TO_LB
import java.util.Locale

/**
 * A soft line chart. [values] draw as a filled line; optional [dots] draw as
 * faint points behind it (for example raw weigh-ins behind the trend).
 */
@Composable
fun TrendChart(
    values: List<Double>,
    color: Color,
    modifier: Modifier = Modifier,
    dots: List<Double>? = null,
    showEndDot: Boolean = true
) {
    val all = values + dots.orEmpty()
    if (values.size < 2 || all.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                "Log a few more to see your trend",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }
    val min = all.min()
    val max = all.max()
    val span = (max - min).takeIf { it > 0.0 } ?: 1.0
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        val pad = 6.dp.toPx()
        val w = size.width
        val h = size.height - pad * 2
        fun x(i: Int, n: Int) = if (n <= 1) w / 2 else i * w / (n - 1)
        fun y(v: Double) = pad + h - ((v - min) / span * h).toFloat()

        listOf(0f, 0.5f, 1f).forEach { f ->
            val gy = pad + h * f
            drawLine(grid.copy(alpha = 0.5f), Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
        }
        dots?.forEachIndexed { i, v ->
            drawCircle(color.copy(alpha = 0.35f), radius = 2.5.dp.toPx(), center = Offset(x(i, dots.size), y(v)))
        }
        val line = Path()
        values.forEachIndexed { i, v ->
            val px = x(i, values.size)
            val py = y(v)
            if (i == 0) line.moveTo(px, py) else line.lineTo(px, py)
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(w, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(line, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        if (showEndDot) {
            val end = Offset(x(values.lastIndex, values.size), y(values.last()))
            drawCircle(color, radius = 4.5.dp.toPx(), center = end)
            drawCircle(Color.Black.copy(alpha = 0.5f), radius = 2.dp.toPx(), center = end)
        }
    }
}

/** A row of rounded tabs, used for in-screen sections. */
@Composable
fun SegmentedTabs(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

/** "68.4 kg" or "150.8 lb" from a kilogram value. */
fun formatWeight(kg: Double, unit: WeightUnit, decimals: Int = 1): String {
    val value = if (unit == WeightUnit.LB) kg * KG_TO_LB else kg
    val text = "%.${decimals}f".format(Locale.US, value).let {
        if (decimals > 0) it.trimEnd('0').trimEnd('.') else it
    }
    return "$text ${unit.name.lowercase()}"
}

/** "+1.2 kg" / "−0.8 kg" from a kilogram difference. */
fun formatWeightChange(kg: Double, unit: WeightUnit): String {
    val sign = if (kg > 0.05) "+" else if (kg < -0.05) "−" else "±"
    return sign + formatWeight(kotlin.math.abs(kg), unit)
}

fun weightIn(unit: WeightUnit, kg: Double): Double = if (unit == WeightUnit.LB) kg * KG_TO_LB else kg
