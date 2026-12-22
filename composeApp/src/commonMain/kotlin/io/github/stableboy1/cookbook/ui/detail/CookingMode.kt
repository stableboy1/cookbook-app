package io.github.stableboy1.cookbook.ui.detail

import io.github.stableboy1.cookbook.resources.timer_start
import io.github.stableboy1.cookbook.resources.cook_timer_started
import io.github.stableboy1.cookbook.resources.cook_timer_hint
import io.github.stableboy1.cookbook.resources.cook_last_step
import io.github.stableboy1.cookbook.resources.cook_next_step
import io.github.stableboy1.cookbook.ui.components.LocalMetric
import io.github.stableboy1.cookbook.data.UnitConverter
import io.github.stableboy1.cookbook.timer.StepTimes
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material.icons.outlined.Timer
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.drop
import io.github.stableboy1.cookbook.ui.components.easyPageFling
import io.github.stableboy1.cookbook.ui.components.slideTo
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import io.github.stableboy1.cookbook.ui.components.linkified
import io.github.stableboy1.cookbook.ui.components.Motion
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.cook_done
import io.github.stableboy1.cookbook.resources.cook_next
import io.github.stableboy1.cookbook.resources.cook_previous
import io.github.stableboy1.cookbook.resources.cook_step_of
import io.github.stableboy1.cookbook.resources.section_extra_info
import io.github.stableboy1.cookbook.resources.section_ingredients
import io.github.stableboy1.cookbook.resources.section_steps
import org.jetbrains.compose.resources.stringResource

/**
 * The step you were on, per recipe: going back to the recipe (or Home) and starting again
 * continues there. Only kept while the app is open.
 */
internal object CookingProgress {
    private val steps = mutableMapOf<Long, Int>()
    fun stepOf(recipeId: Long): Int = steps[recipeId] ?: 0
    fun save(recipeId: Long, step: Int) {
        if (step > 0) steps[recipeId] = step else steps.remove(recipeId)
    }
}

/**
 * Cooking mode: one step at a time in large text, with a wide Next step button, and the
 * ingredients one tab away to tick off. A time in a step gets a card that starts a timer.
 * The recipe name and the way back are in the recipe page's top bar.
 */
@Composable
internal fun CookingMode(
    recipe: Recipe,
    scale: Double,
    checked: Set<Int>,
    onToggle: (Int) -> Unit,
    runningTimers: @Composable () -> Unit,
    isTiming: (step: Int, seconds: Int) -> Boolean,
    onStartTimer: (step: Int, seconds: Int) -> Unit,
    step: Int,
    onStep: (Int) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Continuing halfway opens on the steps, a fresh start on the ingredients.
    val tabs = rememberPagerState(initialPage = if (recipe.ingredients.isEmpty() || step > 0) 1 else 0) { 2 }
    val last = recipe.steps.lastIndex
    val steps = rememberPagerState(initialPage = step.coerceIn(0, last.coerceAtLeast(0))) { recipe.steps.size }
    val current = steps.targetPage.coerceIn(0, last.coerceAtLeast(0))
    val scope = rememberCoroutineScope()
    val onStepNow by rememberUpdatedState(onStep)
    // Remembered however you got there: with the buttons or by swiping.
    LaunchedEffect(steps) { snapshotFlow { steps.targetPage }.drop(1).collect { onStepNow(it) } }

    Column(modifier.fillMaxSize()) {
        PrimaryTabRow(contentColor = LocalAccent.current, selectedTabIndex = tabs.targetPage, containerColor = MaterialTheme.colorScheme.background) {
            Tab(selected = tabs.targetPage == 0, onClick = { scope.launch { tabs.slideTo(0) } }, text = { Text(stringResource(Res.string.section_ingredients)) })
            Tab(selected = tabs.targetPage == 1, onClick = { scope.launch { tabs.slideTo(1) } }, text = { Text(stringResource(Res.string.section_steps)) })
        }
        HorizontalPager(tabs, modifier = Modifier.weight(1f), flingBehavior = easyPageFling(tabs)) { page ->
            Column(Modifier.fillMaxSize()) {
                if (page == 0) {
                    LazyColumn(Modifier.weight(1f)) {
                        itemsIndexed(recipe.ingredients) { index, ingredient ->
                            IngredientLine(ingredient, scale, index in checked) { onToggle(index) }
                        }
                    }
                    runningTimers()
                    Button(
                        onClick = { scope.launch { tabs.slideTo(1) } },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().padding(20.dp).heightIn(min = 64.dp),
                    ) {
                        Text(stringResource(Res.string.section_steps), style = MaterialTheme.typography.titleMedium)
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.padding(start = 8.dp))
                    }
                } else if (last >= 0) {
                    StepProgress(current, last + 1)
                    Text(
                        stringResource(Res.string.cook_step_of, current + 1, last + 1),
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalAccent.current,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    // One step pushes the other away; swiping works too.
                    HorizontalPager(steps, modifier = Modifier.weight(1f), flingBehavior = easyPageFling(steps)) { index ->
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                            val text = recipe.steps[index]
                            Text(
                                if (LocalMetric.current) UnitConverter.addCelsius(text) else text,
                                // As large as fits a phone without much scrolling.
                                style = when {
                                    text.length <= 120 -> MaterialTheme.typography.headlineLarge
                                    text.length <= 240 -> MaterialTheme.typography.headlineMedium
                                    else -> MaterialTheme.typography.headlineSmall
                                },
                            )
                            StepTimes.find(text).distinctBy { it.seconds }.forEach { time ->
                                StepTimer(
                                    // "15min" as "15 min".
                                    time = text.substring(time.range).trim().replace(Regex("(\\d)(\\p{L})"), "$1 $2"),
                                    started = isTiming(index + 1, time.seconds),
                                    onStart = { onStartTimer(index + 1, time.seconds) },
                                )
                            }
                            if (index == last && recipe.notes.isNotBlank()) {
                                Spacer(Modifier.padding(top = 24.dp))
                                Text(stringResource(Res.string.section_extra_info), style = MaterialTheme.typography.titleMedium, color = LocalAccent.current)
                                Text(linkified(recipe.notes), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                    runningTimers()
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 20.dp)) {
                        if (current < last) {
                            Text(stringResource(Res.string.cook_next), style = MaterialTheme.typography.titleSmall, color = LocalAccent.current)
                        }
                        Text(
                            // One line, also when the step itself has several.
                            if (current < last) recipe.steps[current + 1].replace('\n', ' ') else stringResource(Res.string.cook_last_step),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp),
                    ) {
                        OutlinedButton(
                            onClick = { scope.launch { steps.slideTo(current - 1) } },
                            enabled = current > 0,
                            shape = MaterialTheme.shapes.large,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.width(76.dp).heightIn(min = 64.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.cook_previous))
                        }
                        Button(
                            onClick = { if (current < last) scope.launch { steps.slideTo(current + 1) } else onDone() },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.weight(1f).heightIn(min = 64.dp),
                        ) {
                            Text(stringResource(if (current < last) Res.string.cook_next_step else Res.string.cook_done), style = MaterialTheme.typography.titleMedium)
                            Icon(
                                if (current < last) Icons.AutoMirrored.Outlined.ArrowForward else Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One bar per step, so you see how many are left; a single bar when there are a lot. */
@Composable
private fun StepProgress(current: Int, count: Int) {
    val modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)
    if (count > 15) {
        val progress by animateFloatAsState((current + 1f) / count, tween(Motion.PUSH, easing = Motion.Soft))
        LinearProgressIndicator(progress = { progress }, drawStopIndicator = {}, modifier = modifier)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), modifier = modifier) {
            repeat(count) { i ->
                val color by animateColorAsState(
                    if (i <= current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    tween(Motion.PUSH),
                )
                Box(Modifier.weight(1f).height(6.dp).background(color, CircleShape))
            }
        }
    }
}

/** A time from the step ("15 min") with a Start button; once started, the timer runs in the bar below. */
@Composable
private fun StepTimer(time: String, started: Boolean, onStart: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.padding(top = 20.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        ) {
            Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f)) {
                Text(time, style = MaterialTheme.typography.titleLarge)
                Text(stringResource(Res.string.cook_timer_hint), style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = onStart,
                enabled = !started,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.heightIn(min = 56.dp),
            ) {
                Text(stringResource(if (started) Res.string.cook_timer_started else Res.string.timer_start), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Finished: the whole screen dims, with the "Enjoy your meal" sheet sliding up over it. */
@Composable
internal fun CookedOverlay(visible: Boolean, recipe: Recipe, timesCooked: Int, onRate: (Int?) -> Unit, onClose: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(Motion.MEDIUM)), exit = fadeOut(tween(Motion.SHORT))) {
            Box(
                Modifier.fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.32f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            )
        }
        AnimatedVisibility(
            visible = visible,
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)) { it },
            exit = slideOutVertically(tween(Motion.MEDIUM)) { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            CookedSheet(recipe, timesCooked.coerceAtLeast(1), onRate = onRate, onClose = onClose)
        }
    }
}
