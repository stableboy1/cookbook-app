package io.github.stableboy1.cookbook.ui.detail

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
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
 * Cooking mode: one step at a time in large text, with big Previous/Next buttons, and the
 * ingredients one tab away to tick off. Times in a step still start a timer.
 * The recipe name and the way back are in the recipe page's top bar.
 */
@Composable
internal fun CookingMode(
    recipe: Recipe,
    scale: Double,
    checked: Set<Int>,
    onToggle: (Int) -> Unit,
    onStepTime: (step: Int, seconds: Int) -> Unit,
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
                    Button(
                        onClick = { scope.launch { tabs.slideTo(1) } },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().padding(20.dp).heightIn(min = 64.dp),
                    ) {
                        Text(stringResource(Res.string.section_steps), style = MaterialTheme.typography.titleMedium)
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.padding(start = 8.dp))
                    }
                } else if (last >= 0) {
                    val progress by animateFloatAsState((current + 1f) / (last + 1f), tween(Motion.PUSH, easing = Motion.Soft))
                    LinearProgressIndicator(
                        progress = { progress },
                        drawStopIndicator = {},
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                    Text(
                        stringResource(Res.string.cook_step_of, current + 1, last + 1),
                        style = MaterialTheme.typography.labelLarge,
                        color = LocalAccent.current,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    // One step pushes the other away; swiping works too.
                    HorizontalPager(steps, modifier = Modifier.weight(1f), flingBehavior = easyPageFling(steps)) { index ->
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                            StepText(
                                recipe.steps[index],
                                onTime = { seconds -> onStepTime(index + 1, seconds) },
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            if (index == last && recipe.notes.isNotBlank()) {
                                Spacer(Modifier.padding(top = 24.dp))
                                Text(stringResource(Res.string.section_extra_info), style = MaterialTheme.typography.titleMedium, color = LocalAccent.current)
                                Text(linkified(recipe.notes), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(20.dp)) {
                        OutlinedButton(
                            onClick = { scope.launch { steps.slideTo(current - 1) } },
                            enabled = current > 0,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.weight(1f).heightIn(min = 64.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                            Text(stringResource(Res.string.cook_previous), modifier = Modifier.padding(start = 6.dp))
                        }
                        Button(
                            onClick = { if (current < last) scope.launch { steps.slideTo(current + 1) } else onDone() },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.weight(1f).heightIn(min = 64.dp),
                        ) {
                            Text(stringResource(if (current < last) Res.string.cook_next else Res.string.cook_done), style = MaterialTheme.typography.titleMedium)
                            Icon(
                                if (current < last) Icons.AutoMirrored.Filled.ArrowForward else Icons.Filled.Check,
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
