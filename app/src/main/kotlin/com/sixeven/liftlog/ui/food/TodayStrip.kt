package com.sixeven.liftlog.ui.food

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.sixeven.liftlog.data.repository.FoodRepository
import com.sixeven.liftlog.domain.food.DayTotals
import com.sixeven.liftlog.domain.food.TargetsResult
import com.sixeven.liftlog.ui.components.LiftCard
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class TodaySummary(val targets: TargetsResult? = null, val totals: DayTotals = DayTotals())

@HiltViewModel
class TodayViewModel @Inject constructor(repository: FoodRepository) : ViewModel() {
    val summary: StateFlow<TodaySummary> =
        combine(repository.targets, repository.entries(LocalDate.now())) { targets, entries ->
            TodaySummary(targets, DayTotals.of(entries))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodaySummary())
}

/** Today's food at a glance on the Train tab; opens the Food tab. */
@Composable
fun TodayStrip(onOpenFood: () -> Unit, modifier: Modifier = Modifier, viewModel: TodayViewModel = hiltViewModel()) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val targets = (summary.targets as? TargetsResult.Ready)?.targets
    LiftCard(onClick = onOpenFood, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (targets != null) {
                CalorieRing(summary.totals.kcal, targets.kcal, size = 56.dp, stroke = 6.dp, showLabel = false)
            } else {
                Icon(Icons.Filled.Restaurant, contentDescription = null, tint = CaloriesColor)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("TODAY'S FOOD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (targets != null) {
                    val left = targets.kcal - summary.totals.kcal
                    val protein = (targets.proteinG - summary.totals.proteinG).roundToInt()
                    Text(
                        if (left >= 0) "${kcalText(left)} kcal left" else "${kcalText(-left)} kcal over",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        if (protein > 0) "$protein g protein to go" else "Protein goal reached",
                        style = MaterialTheme.typography.bodySmall,
                        color = ProteinColor
                    )
                } else if (summary.targets == null) {
                    Text("Loading…", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (summary.targets is TargetsResult.UnderAge) {
                    Text("${kcalText(summary.totals.kcal)} kcal logged", style = MaterialTheme.typography.titleMedium)
                    Text("Eat regular meals with protein", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text("Set your calorie and protein targets", style = MaterialTheme.typography.titleSmall)
                    Text("Log meals and get food tips for your goal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
