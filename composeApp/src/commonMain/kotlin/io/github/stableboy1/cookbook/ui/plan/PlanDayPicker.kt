package io.github.stableboy1.cookbook.ui.plan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.platform.todayEpochDay
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.plan_already
import io.github.stableboy1.cookbook.resources.plan_free_day
import io.github.stableboy1.cookbook.resources.plan_next_week
import io.github.stableboy1.cookbook.resources.plan_on_day
import io.github.stableboy1.cookbook.resources.plan_pick_title
import io.github.stableboy1.cookbook.resources.plan_previous_week
import io.github.stableboy1.cookbook.resources.plan_view_month
import io.github.stableboy1.cookbook.resources.plan_view_week
import io.github.stableboy1.cookbook.resources.plan_week_of
import io.github.stableboy1.cookbook.ui.components.VegetarianMark
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Picks a day for "Plan" (recipe page, wheel). Week view lists what's already planned on each day;
 * month view is a calendar with the chosen day's meals below. The last view used is remembered.
 * Returns days since 1970-01-01.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanDayDialog(repository: RecipeRepository, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    val weekView by repository.observePlanPickerWeek().collectAsState(initial = true)
    val today = todayEpochDay()

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 12.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(stringResource(Res.string.plan_pick_title), style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = weekView,
                    onClick = { scope.launch { repository.setPlanPickerWeek(true) } },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(Res.string.plan_view_week)) }
                SegmentedButton(
                    selected = !weekView,
                    onClick = { scope.launch { repository.setPlanPickerWeek(false) } },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(Res.string.plan_view_month)) }
            }
            if (weekView) WeekPicker(repository, today, onPick) else MonthPicker(repository, today, onPick)
        }
    }
}

@Composable
private fun WeekPicker(repository: RecipeRepository, today: Int, onPick: (Int) -> Unit) {
    var start by rememberSaveable { mutableIntStateOf(Days.weekStart(today)) }
    val planned by remember(start) { repository.observePlanned(start, start + 6) }.collectAsState(initial = emptyList())
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { start -= 7 }) {
            Icon(Icons.Outlined.ChevronLeft, contentDescription = stringResource(Res.string.plan_previous_week))
        }
        Text(
            stringResource(Res.string.plan_week_of, dayLabel(start, relative = false)),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { start += 7 }) {
            Icon(Icons.Outlined.ChevronRight, contentDescription = stringResource(Res.string.plan_next_week))
        }
    }
    for (day in start..start + 6) {
        val meals = planned.filter { it.day == day }
        val past = day < today
        Surface(
            onClick = { onPick(day) },
            enabled = !past,
            shape = MaterialTheme.shapes.large,
            color = if (day == today) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (past) 0.35f else 0.7f),
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        dayLabel(day),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (past) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    if (meals.isEmpty()) {
                        Text(stringResource(Res.string.plan_free_day), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        meals.forEach { meal ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(meal.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                if (meal.vegetarian) VegetarianMark(Modifier.padding(start = 4.dp), size = 14.dp)
                            }
                        }
                    }
                }
                if (!past) Icon(Icons.Outlined.Add, contentDescription = stringResource(Res.string.plan_on_day, dayLabel(day)), tint = LocalAccent.current, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthPicker(repository: RecipeRepository, today: Int, onPick: (Int) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = today * 86_400_000L)
    val selected = state.selectedDateMillis?.let { (it / 86_400_000L).toInt() }
    val planned by remember(selected) {
        repository.observePlanned(selected ?: today, selected ?: today)
    }.collectAsState(initial = emptyList())
    DatePicker(
        state = state,
        title = null,
        headline = null,
        showModeToggle = false,
        colors = DatePickerDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    )
    if (selected != null) {
        Text(
            if (planned.isEmpty()) stringResource(Res.string.plan_free_day)
            else stringResource(Res.string.plan_already, planned.joinToString(", ") { it.title }),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Button(
            onClick = { onPick(selected) },
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) { Text(stringResource(Res.string.plan_on_day, dayLabel(selected))) }
    }
}
