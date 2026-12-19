package io.github.stableboy1.cookbook.ui.detail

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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.cook_done
import io.github.stableboy1.cookbook.resources.cook_next
import io.github.stableboy1.cookbook.resources.cook_previous
import io.github.stableboy1.cookbook.resources.cook_step_of
import io.github.stableboy1.cookbook.resources.cook_stop
import io.github.stableboy1.cookbook.resources.section_extra_info
import io.github.stableboy1.cookbook.resources.section_ingredients
import io.github.stableboy1.cookbook.resources.section_steps
import org.jetbrains.compose.resources.stringResource

/**
 * Cooking mode: one step at a time in large text, with big Previous/Next buttons, and the
 * ingredients one tab away to tick off. Times in a step still start a timer.
 */
@Composable
internal fun CookingMode(
    recipe: Recipe,
    scale: Double,
    checked: Set<Int>,
    onToggle: (Int) -> Unit,
    onStepTime: (step: Int, seconds: Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    timesCooked: Int = 0,
    onCooked: () -> Unit = {},
    onRate: (Int?) -> Unit = {},
) {
    var finished by rememberSaveable { mutableStateOf(false) }
    var cookedCount by rememberSaveable { mutableStateOf(0) }
    Box(modifier.fillMaxSize()) {
    var step by rememberSaveable { mutableStateOf(0) }
    var tab by rememberSaveable { mutableStateOf(if (recipe.ingredients.isEmpty()) 1 else 0) }
    val last = recipe.steps.lastIndex
    val current = step.coerceIn(0, last.coerceAtLeast(0))

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp, end = 20.dp)) {
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.cook_stop)) }
            Text(recipe.title, style = MaterialTheme.typography.titleLarge, maxLines = 1, modifier = Modifier.weight(1f))
        }
        PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(Res.string.section_ingredients)) })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(Res.string.section_steps)) })
        }
        if (tab == 0) {
            LazyColumn(Modifier.weight(1f)) {
                itemsIndexed(recipe.ingredients) { index, ingredient ->
                    IngredientLine(ingredient, scale, index in checked) { onToggle(index) }
                }
            }
            Button(
                onClick = { tab = 1 },
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().padding(20.dp).heightIn(min = 64.dp),
            ) {
                Text(stringResource(Res.string.section_steps), style = MaterialTheme.typography.titleMedium)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.padding(start = 8.dp))
            }
        } else if (last >= 0) {
            val progress by animateFloatAsState((current + 1f) / (last + 1f), tween(Motion.MEDIUM))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            )
            Text(
                stringResource(Res.string.cook_step_of, current + 1, last + 1),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            // The next step slides in from the right (from the left when going back).
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(tween(Motion.MEDIUM)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(Motion.MEDIUM)))
                        .togetherWith(slideOutHorizontally(tween(Motion.MEDIUM)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(Motion.SHORT)))
                },
                modifier = Modifier.weight(1f),
            ) { index ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
                Text(
                    stepText(recipe.steps[index]) { seconds -> onStepTime(index + 1, seconds) },
                    style = MaterialTheme.typography.headlineSmall,
                )
                if (index == last && recipe.notes.isNotBlank()) {
                    Spacer(Modifier.padding(top = 24.dp))
                    Text(stringResource(Res.string.section_extra_info), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(linkified(recipe.notes), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 4.dp))
                }
            }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(20.dp)) {
                OutlinedButton(
                    onClick = { step = current - 1 },
                    enabled = current > 0,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.weight(1f).heightIn(min = 64.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Text(stringResource(Res.string.cook_previous), modifier = Modifier.padding(start = 6.dp))
                }
                Button(
                    onClick = { if (current < last) step = current + 1 else { cookedCount = timesCooked + 1; onCooked(); finished = true } },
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
    // Finished: a dimmed recipe with the "Enjoy your meal" sheet sliding up over it.
    AnimatedVisibility(finished, enter = fadeIn(tween(Motion.MEDIUM)), exit = fadeOut(tween(Motion.SHORT))) {
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.32f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        )
    }
    AnimatedVisibility(
        visible = finished,
        enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow)) { it },
        exit = slideOutVertically(tween(Motion.MEDIUM)) { it },
        modifier = Modifier.align(Alignment.BottomCenter),
    ) {
        CookedSheet(recipe, cookedCount.coerceAtLeast(1), onRate = onRate, onClose = onClose)
    }
    }
}
