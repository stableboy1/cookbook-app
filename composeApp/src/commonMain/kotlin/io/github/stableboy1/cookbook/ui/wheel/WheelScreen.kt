package io.github.stableboy1.cookbook.ui.wheel

import androidx.compose.animation.AnimatedVisibility
import io.github.stableboy1.cookbook.ui.components.readableWidth
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.platform.todayEpochDay
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.filter_favorites
import io.github.stableboy1.cookbook.resources.filter_rating_min
import io.github.stableboy1.cookbook.resources.plan_remove
import io.github.stableboy1.cookbook.resources.plan_today
import io.github.stableboy1.cookbook.resources.plan_tomorrow
import io.github.stableboy1.cookbook.resources.vegetarian
import io.github.stableboy1.cookbook.resources.wheel_add_to_plan
import io.github.stableboy1.cookbook.resources.wheel_candidates
import io.github.stableboy1.cookbook.resources.wheel_count_days
import io.github.stableboy1.cookbook.resources.wheel_count_one
import io.github.stableboy1.cookbook.resources.wheel_count_title
import io.github.stableboy1.cookbook.resources.wheel_less
import io.github.stableboy1.cookbook.resources.wheel_more
import io.github.stableboy1.cookbook.resources.wheel_next_monday
import io.github.stableboy1.cookbook.resources.wheel_none
import io.github.stableboy1.cookbook.resources.wheel_only
import io.github.stableboy1.cookbook.resources.wheel_open
import io.github.stableboy1.cookbook.resources.wheel_pick_date
import io.github.stableboy1.cookbook.resources.wheel_plan_one
import io.github.stableboy1.cookbook.resources.wheel_quick
import io.github.stableboy1.cookbook.resources.wheel_reroll
import io.github.stableboy1.cookbook.resources.wheel_spin
import io.github.stableboy1.cookbook.resources.wheel_spin_n
import io.github.stableboy1.cookbook.resources.wheel_start_day
import io.github.stableboy1.cookbook.resources.wheel_title
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.VegetarianMark
import io.github.stableboy1.cookbook.ui.plan.Days
import io.github.stableboy1.cookbook.ui.plan.PlanDayDialog
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.FastForward
import io.github.stableboy1.cookbook.resources.wheel_skip
import org.jetbrains.compose.resources.stringResource
import kotlin.math.min
import kotlin.random.Random

/** Slice colours: the app's greens and warm beiges, alternating light and dark. */
private val sliceColors = listOf(
    Color(0xFF4E6E4B) to Color.White,
    Color(0xFFE8DCC4) to Color(0xFF1E1E1A),
    Color(0xFF7A9E7E) to Color.White,
    Color(0xFFF3ECDD) to Color(0xFF1E1E1A),
    Color(0xFFA0603F) to Color.White,
    Color(0xFFC9B99A) to Color(0xFF1E1E1A),
)

private const val MAX_SLICES = 12
private val spinEasing = CubicBezierEasing(0.12f, 0.7f, 0.15f, 1f)

/** Up to 12 recipes for the wheel, always including [target] when given. Returns slices and the target's index. */
private fun slicesFor(pool: List<RecipeSummary>, target: RecipeSummary?): Pair<List<RecipeSummary>, Int> {
    if (target == null) return pool.shuffled().take(MAX_SLICES) to -1
    val list = (pool.filter { it.id != target.id }.shuffled().take(MAX_SLICES - 1) + target).shuffled()
    return list to list.indexOfFirst { it.id == target.id }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WheelScreen(
    viewModel: WheelViewModel,
    onBack: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
    onPlanned: (firstDay: Int) -> Unit,
) {
    val candidates by viewModel.candidates.collectAsStateWithLifecycle()
    val pool = candidates.orEmpty()
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var slices by remember { mutableStateOf<List<RecipeSummary>>(emptyList()) }
    // A new set of choices shows a fresh wheel (not while it's turning).
    val poolKey = pool.map { it.id }
    LaunchedEffect(poolKey) { if (!viewModel.spinning) slices = slicesFor(pool, null).first }
    var choosingStart by remember { mutableStateOf(false) }
    var pickingDate by remember { mutableStateOf(false) }
    val choices = viewModel.choices
    val busy = viewModel.spinning
    // "Skip": the remaining spins land at once.
    var skipping by remember { mutableStateOf(false) }

    fun spin() {
        if (busy || pool.isEmpty()) return
        viewModel.spinning = true
        skipping = false
        viewModel.results.clear()
        scope.launch {
            try {
                repeat(viewModel.count) { n ->
                    val target = viewModel.pickNew() ?: return@repeat
                    // The wheel shows recipes not picked yet, so it never lands twice on the same one.
                    val taken = viewModel.results.map { it.id }.toSet()
                    val (list, index) = slicesFor(pool.filter { it.id !in taken }, target)
                    slices = list
                    val sweep = 360f / list.size
                    val center = (index + 0.5f) * sweep + (Random.nextFloat() - 0.5f) * sweep * 0.6f
                    val current = rotation.value
                    val turns = if (n == 0) 4 else 2
                    var end = current - current.mod(360f) + (360f - center).mod(360f)
                    while (end < current + 360f * turns) end += 360f
                    if (!skipping) {
                        try {
                            rotation.animateTo(end, tween(if (n == 0) 3200 else 1700, easing = spinEasing))
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            // Skip stops the turning wheel; anything else really cancels.
                            if (!skipping) throw e
                        }
                    }
                    if (skipping) rotation.snapTo(end)
                    viewModel.results.add(target)
                    if (!skipping) delay(350)
                }
            } finally {
                viewModel.spinning = false
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.wheel_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .readableWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            Text(stringResource(Res.string.wheel_only), color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceChip(choices.vegetarian, stringResource(Res.string.vegetarian), Icons.Filled.Eco, !busy) {
                    viewModel.update(choices.copy(vegetarian = !choices.vegetarian))
                }
                ChoiceChip(choices.quick, stringResource(Res.string.wheel_quick), Icons.Filled.Schedule, !busy) {
                    viewModel.update(choices.copy(quick = !choices.quick))
                }
                ChoiceChip(choices.topRated, stringResource(Res.string.filter_rating_min, 4), Icons.Filled.Star, !busy) {
                    viewModel.update(choices.copy(topRated = !choices.topRated))
                }
                ChoiceChip(choices.favorites, stringResource(Res.string.filter_favorites), Icons.Filled.Favorite, !busy) {
                    viewModel.update(choices.copy(favorites = !choices.favorites))
                }
            }

            Text(stringResource(Res.string.wheel_count_title), style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                ChoiceChip(viewModel.count == 1, stringResource(Res.string.wheel_count_one), null, !busy) { viewModel.chooseCount(1) }
                ChoiceChip(viewModel.count == 5, stringResource(Res.string.wheel_count_days, 5), null, !busy) { viewModel.chooseCount(5) }
                ChoiceChip(viewModel.count == 7, stringResource(Res.string.wheel_count_days, 7), null, !busy) { viewModel.chooseCount(7) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { viewModel.chooseCount(viewModel.count - 1) }, enabled = !busy && viewModel.count > 1) {
                        Icon(Icons.Filled.Remove, contentDescription = stringResource(Res.string.wheel_less))
                    }
                    Text("${viewModel.count}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.widthIn(min = 24.dp))
                    IconButton(onClick = { viewModel.chooseCount(viewModel.count + 1) }, enabled = !busy && viewModel.count < 14) {
                        Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.wheel_more))
                    }
                }
            }

            Text(
                if (candidates != null && pool.isEmpty()) stringResource(Res.string.wheel_none)
                else stringResource(Res.string.wheel_candidates, pool.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Wheel(slices, rotation.value, Modifier.align(Alignment.CenterHorizontally).size(300.dp))

            if (busy) {
                OutlinedButton(
                    onClick = {
                        skipping = true
                        scope.launch { rotation.stop() }
                    },
                    enabled = !skipping,
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 56.dp).widthIn(min = 180.dp),
                ) {
                    Icon(Icons.Filled.FastForward, contentDescription = null)
                    Text(stringResource(Res.string.wheel_skip), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 8.dp))
                }
            } else {
                Button(
                    onClick = { spin() },
                    enabled = pool.isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 56.dp).widthIn(min = 180.dp),
                ) {
                    Text(
                        if (viewModel.count == 1) stringResource(Res.string.wheel_spin) else stringResource(Res.string.wheel_spin_n, viewModel.count),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }

            val results = viewModel.results
            if (viewModel.count == 1 || (results.size == 1 && !busy)) {
                results.firstOrNull()?.let { r ->
                    key(r.id) {
                        PopIn { SingleResult(r, onOpen = { onOpenRecipe(r.id) }, onPlan = { choosingStart = true }) }
                    }
                }
            } else {
                results.forEachIndexed { i, r ->
                    key(r.id) {
                        ResultRow(
                            number = i + 1,
                            recipe = r,
                            enabled = !busy,
                            onOpen = { onOpenRecipe(r.id) },
                            onReroll = { viewModel.reroll(i) },
                            onRemove = { viewModel.remove(i) },
                        )
                    }
                }
                if (results.isNotEmpty() && !busy) {
                    Button(
                        onClick = { choosingStart = true },
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.wheel_add_to_plan))
                    }
                }
            }
        }
    }

    if (choosingStart) {
        StartDayDialog(
            onPick = { day ->
                choosingStart = false
                viewModel.addToPlan(day) { onPlanned(day) }
            },
            onPickDate = {
                choosingStart = false
                pickingDate = true
            },
            onDismiss = { choosingStart = false },
        )
    }
    if (pickingDate) {
        PlanDayDialog(
            repository = viewModel.repository,
            onPick = { day ->
                pickingDate = false
                viewModel.addToPlan(day) { onPlanned(day) }
            },
            onDismiss = { pickingDate = false },
        )
    }
}

/** Pops in once when first shown. */
@Composable
private fun PopIn(content: @Composable () -> Unit) {
    val state = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(state, enter = fadeIn() + scaleIn(initialScale = 0.88f)) { content() }
}

@Composable
private fun ChoiceChip(
    selected: Boolean,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = { Text(label) },
        leadingIcon = icon?.let { { Icon(it, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) } },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
            iconColor = LocalAccent.current,
        ),
        modifier = Modifier.height(40.dp),
    )
}

/** The wheel itself: coloured slices with recipe names, turned by [rotation]; the pointer sits on top. */
@Composable
private fun Wheel(slices: List<RecipeSummary>, rotation: Float, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val label = MaterialTheme.typography.labelMedium
    val pointer = Color(0xFFC0392B)
    val hub = MaterialTheme.colorScheme.surfaceContainerLowest
    val empty = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(modifier) {
        val radius = min(size.width, size.height) / 2f - 6.dp.toPx()
        val c = Offset(size.width / 2f, size.height / 2f + 4.dp.toPx())
        val box = Size(radius * 2, radius * 2)
        val topLeft = Offset(c.x - radius, c.y - radius)
        if (slices.isEmpty()) {
            drawCircle(empty, radius, c)
        } else {
            val sweep = 360f / slices.size
            rotate(rotation, pivot = c) {
                slices.forEachIndexed { i, r ->
                    val (bg, fg) = sliceColors[if (slices.size % 2 == 1 && i == slices.lastIndex && i > 0) 2 else i % sliceColors.size]
                    drawArc(bg, startAngle = -90f + i * sweep, sweepAngle = sweep, useCenter = true, topLeft = topLeft, size = box)
                    rotate(-90f + (i + 0.5f) * sweep, pivot = c) {
                        val maxW = (radius * 0.68f).toInt()
                        val layout = measurer.measure(
                            r.title,
                            style = label.copy(color = fg),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            constraints = Constraints(maxWidth = maxW),
                        )
                        translate(left = c.x + radius * 0.9f - layout.size.width, top = c.y - layout.size.height / 2f) {
                            drawText(layout)
                        }
                    }
                }
            }
        }
        drawCircle(Color.Black.copy(alpha = 0.12f), radius, c, style = Stroke(2.dp.toPx()))
        drawCircle(hub, radius * 0.17f, c)
        // Pointer at the top.
        val w = 14.dp.toPx()
        val path = Path().apply {
            moveTo(c.x - w, c.y - radius - 8.dp.toPx())
            lineTo(c.x + w, c.y - radius - 8.dp.toPx())
            lineTo(c.x, c.y - radius + 18.dp.toPx())
            close()
        }
        drawPath(path, pointer)
    }
}

@Composable
private fun SingleResult(recipe: RecipeSummary, onOpen: () -> Unit, onPlan: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest, shadowElevation = 2.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            RecipeImage(recipe.photoPath, contentDescription = null, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        recipe.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (recipe.vegetarian) VegetarianMark(Modifier.padding(horizontal = 6.dp), size = 18.dp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onOpen) { Text(stringResource(Res.string.wheel_open)) }
                    OutlinedButton(onClick = onPlan) { Text(stringResource(Res.string.wheel_plan_one)) }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(
    number: Int,
    recipe: RecipeSummary,
    enabled: Boolean,
    onOpen: () -> Unit,
    onReroll: () -> Unit,
    onRemove: () -> Unit,
) {
    PopIn {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(enabled = enabled, onClick = onOpen).padding(start = 12.dp),
            ) {
                Text("$number", style = MaterialTheme.typography.titleMedium, color = LocalAccent.current, modifier = Modifier.widthIn(min = 22.dp))
                RecipeImage(recipe.photoPath, contentDescription = null, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                Text(
                    recipe.title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 12.dp).weight(1f),
                )
                if (recipe.vegetarian) VegetarianMark(Modifier.padding(horizontal = 6.dp), size = 18.dp)
                IconButton(onClick = onReroll, enabled = enabled) {
                    Icon(Icons.Filled.Refresh, contentDescription = stringResource(Res.string.wheel_reroll))
                }
                IconButton(onClick = onRemove, enabled = enabled) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.plan_remove, recipe.title))
                }
            }
        }
    }
}

/** First day of the menu: today, tomorrow, next Monday, or any date. */
@Composable
private fun StartDayDialog(onPick: (Int) -> Unit, onPickDate: () -> Unit, onDismiss: () -> Unit) {
    val today = todayEpochDay()
    val nextMonday = Days.weekStart(today) + 7
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.wheel_start_day)) },
        text = {
            Column {
                listOf(
                    stringResource(Res.string.plan_today) to today,
                    stringResource(Res.string.plan_tomorrow) to today + 1,
                    stringResource(Res.string.wheel_next_monday) to nextMonday,
                ).forEach { (label, day) ->
                    TextButton(onClick = { onPick(day) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Text(label, modifier = Modifier.fillMaxWidth())
                    }
                }
                TextButton(onClick = onPickDate, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.wheel_pick_date), modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
