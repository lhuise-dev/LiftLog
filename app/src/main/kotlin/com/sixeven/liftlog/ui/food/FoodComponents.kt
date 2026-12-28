package com.sixeven.liftlog.ui.food

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sixeven.liftlog.domain.food.FoodItem
import com.sixeven.liftlog.domain.food.FoodLimits
import com.sixeven.liftlog.domain.food.Meal
import com.sixeven.liftlog.ui.components.PrimaryButton
import com.sixeven.liftlog.ui.theme.LiftColors
import java.util.Locale
import kotlin.math.roundToInt

val ProteinColor: Color @Composable get() = LiftColors.Aqua
val CarbsColor: Color @Composable get() = LiftColors.Shoulders
val FatColor: Color @Composable get() = LiftColors.Glutes
val CaloriesColor: Color @Composable get() = LiftColors.Lime

fun kcalText(value: Double): String = String.format(Locale.US, "%,d", value.roundToInt())

fun gramsText(value: Double): String = "${value.roundToInt()} g"

fun servingsText(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

/** Ring that fills as calories are eaten; turns orange when over. */
@Composable
fun CalorieRing(
    eaten: Double,
    target: Int,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    stroke: Dp = 12.dp,
    showLabel: Boolean = true
) {
    val fraction by animateFloatAsState(
        targetValue = if (target <= 0) 0f else (eaten / target).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "calories"
    )
    val over = eaten > target
    val track = MaterialTheme.colorScheme.surfaceVariant
    val color = if (over) LiftColors.Ember else CaloriesColor
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val width = stroke.toPx()
            val inset = width / 2
            val arcSize = Size(this.size.width - width, this.size.height - width)
            drawArc(track, -90f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(width, cap = StrokeCap.Round))
            drawArc(color, -90f, 360f * fraction, false, Offset(inset, inset), arcSize, style = Stroke(width, cap = StrokeCap.Round))
        }
        if (showLabel) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val left = target - eaten
            Text(kcalText(kotlin.math.abs(left)), style = MaterialTheme.typography.headlineSmall)
            Text(
                if (left >= 0) "kcal left" else "kcal over",
                style = MaterialTheme.typography.labelMedium,
                color = if (left >= 0) MaterialTheme.colorScheme.onSurfaceVariant else LiftColors.Ember
            )
        }
    }
}

@Composable
fun MacroBar(label: String, eaten: Double, target: Int, color: Color, modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState(
        targetValue = if (target <= 0) 0f else (eaten / target).toFloat().coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = label
    )
    Column(modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(
                "${eaten.roundToInt()} / $target g",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(CircleShape),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {}
        )
    }
}

/** A food in a list: name, serving and calories, with an optional trailing action. */
@Composable
fun FoodRow(
    food: FoodItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    servings: Double = 1.0,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(food.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val serving = if (servings == 1.0) food.servingLabel else "${servingsText(servings)} × ${food.servingLabel}"
            Text(
                listOfNotNull(food.brand, serving).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("${kcalText(food.kcal * servings)} kcal", style = MaterialTheme.typography.titleSmall)
            Text(
                "${gramsText(food.proteinG * servings)} protein",
                style = MaterialTheme.typography.labelSmall,
                color = ProteinColor
            )
        }
        trailing?.let {
            Spacer(Modifier.width(4.dp))
            it()
        }
    }
}

/** Choose how much and which meal; used to add a food and to edit a logged one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServingSheet(
    food: FoodItem,
    initialServings: Double,
    initialMeal: Meal,
    confirmLabel: String,
    onConfirm: (servings: Double, meal: Meal) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var amount by rememberSaveable { mutableStateOf(servingsText(initialServings)) }
    var meal by rememberSaveable { mutableStateOf(initialMeal) }
    val servings = amount.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it <= FoodLimits.MAX_SERVINGS }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(food.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    listOfNotNull(food.brand, "1 serving = ${food.servingLabel}").joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalIconButton(onClick = { amount = servingsText(((servings ?: 1.0) - 0.5).coerceAtLeast(0.5)) }) {
                    Icon(Icons.Filled.Remove, contentDescription = "Less")
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { text -> amount = text.filter { it.isDigit() || it == '.' || it == ',' }.take(5) },
                    label = { Text("Servings") },
                    singleLine = true,
                    isError = servings == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalIconButton(onClick = { amount = servingsText(((servings ?: 0.5) + 0.5).coerceAtMost(FoodLimits.MAX_SERVINGS)) }) {
                    Icon(Icons.Filled.Add, contentDescription = "More")
                }
            }
            val s = servings ?: 0.0
            Row(Modifier.fillMaxWidth()) {
                NutrientCell(kcalText(food.kcal * s), "kcal", CaloriesColor, Modifier.weight(1f))
                NutrientCell(gramsText(food.proteinG * s), "protein", ProteinColor, Modifier.weight(1f))
                NutrientCell(gramsText(food.carbsG * s), "carbs", CarbsColor, Modifier.weight(1f))
                NutrientCell(gramsText(food.fatG * s), "fat", FatColor, Modifier.weight(1f))
            }
            MealPicker(meal, { meal = it })
            PrimaryButton(
                confirmLabel,
                onClick = { servings?.let { onConfirm(it, meal) } },
                enabled = servings != null,
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.align(Alignment.CenterHorizontally)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Remove", color = MaterialTheme.colorScheme.error) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    }
}

@Composable
fun MealPicker(selected: Meal, onSelect: (Meal) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp)
    ) {
        Meal.entries.forEach { meal ->
            val active = meal == selected
            Text(
                meal.title,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (active) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(meal) }
                    .padding(vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun NutrientCell(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Calories (and optionally macros) typed straight in, for meals not in any list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddSheet(
    initialMeal: Meal,
    onAdd: (FoodItem, Meal) -> Unit,
    onDismiss: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var kcal by rememberSaveable { mutableStateOf("") }
    var protein by rememberSaveable { mutableStateOf("") }
    var carbs by rememberSaveable { mutableStateOf("") }
    var fat by rememberSaveable { mutableStateOf("") }
    var meal by rememberSaveable { mutableStateOf(initialMeal) }
    fun number(text: String) = text.replace(',', '.').toDoubleOrNull()
    val kcalValue = number(kcal)?.takeIf { it in 1.0..5000.0 }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Quick add", style = MaterialTheme.typography.titleLarge)
            Text(
                "For home cooking or restaurant meals. A rough estimate is fine.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(40) },
                label = { Text("Name (optional)") },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
            DecimalField(kcal, { kcal = it }, "Calories", "kcal", Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DecimalField(protein, { protein = it }, "Protein", "g", Modifier.weight(1f))
                DecimalField(carbs, { carbs = it }, "Carbs", "g", Modifier.weight(1f))
                DecimalField(fat, { fat = it }, "Fat", "g", Modifier.weight(1f))
            }
            MealPicker(meal, { meal = it })
            PrimaryButton(
                "Add",
                onClick = {
                    val value = kcalValue ?: return@PrimaryButton
                    onAdd(
                        FoodItem(
                            key = "quick:" + java.util.UUID.randomUUID(),
                            name = name.trim().ifEmpty { "Quick add" },
                            servingLabel = "1 serving",
                            kcal = value,
                            proteinG = number(protein)?.coerceIn(0.0, 500.0) ?: 0.0,
                            carbsG = number(carbs)?.coerceIn(0.0, 1000.0) ?: 0.0,
                            fatG = number(fat)?.coerceIn(0.0, 500.0) ?: 0.0,
                            source = com.sixeven.liftlog.domain.food.FoodSource.QUICK_ADD
                        ),
                        meal
                    )
                },
                enabled = kcalValue != null,
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Cancel") }
        }
    }
}

@Composable
private fun DecimalField(value: String, onValue: (String) -> Unit, label: String, suffix: String, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onValue(text.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) },
        label = { Text(label) },
        suffix = { Text(suffix) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    )
}
