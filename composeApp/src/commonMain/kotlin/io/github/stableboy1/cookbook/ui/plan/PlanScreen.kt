package io.github.stableboy1.cookbook.ui.plan

import kotlinx.coroutines.launch
import io.github.stableboy1.cookbook.ui.components.slideTo
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import io.github.stableboy1.cookbook.resources.shopping_removed_more
import io.github.stableboy1.cookbook.resources.shopping_removed_one
import io.github.stableboy1.cookbook.resources.undo
import org.jetbrains.compose.resources.getString
import kotlinx.coroutines.flow.collectLatest
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.foundation.layout.fillMaxHeight
import io.github.stableboy1.cookbook.ui.shopping.ClearListDialog
import androidx.compose.foundation.clickable
import io.github.stableboy1.cookbook.ui.components.readableWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.SwapVert
import io.github.stableboy1.cookbook.resources.plan_move
import io.github.stableboy1.cookbook.resources.plan_moving
import io.github.stableboy1.cookbook.resources.plan_spin_card
import io.github.stableboy1.cookbook.resources.wheel_title
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.data.PlannedMeal
import io.github.stableboy1.cookbook.platform.todayEpochDay
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.plan_add
import io.github.stableboy1.cookbook.resources.plan_add_to
import io.github.stableboy1.cookbook.resources.plan_hint
import io.github.stableboy1.cookbook.resources.plan_next_week
import io.github.stableboy1.cookbook.resources.plan_pick_day
import io.github.stableboy1.cookbook.resources.plan_previous_week
import io.github.stableboy1.cookbook.resources.plan_remove
import io.github.stableboy1.cookbook.resources.plan_this_week
import io.github.stableboy1.cookbook.resources.plan_title
import io.github.stableboy1.cookbook.resources.plan_week_of
import io.github.stableboy1.cookbook.resources.search_placeholder
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.VegetarianMark
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.ShoppingList
import io.github.stableboy1.cookbook.platform.ShareRequest
import io.github.stableboy1.cookbook.platform.rememberRecipeSharer
import io.github.stableboy1.cookbook.ui.components.unitLabels
import io.github.stableboy1.cookbook.ui.shopping.ShoppingTab
import io.github.stableboy1.cookbook.ui.shopping.ShoppingViewModel
import io.github.stableboy1.cookbook.resources.shopping_share
import io.github.stableboy1.cookbook.resources.shopping_tab_week
import io.github.stableboy1.cookbook.resources.shopping_title
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import org.jetbrains.compose.resources.stringResource

/**
 * A simple week planner: each day lists the recipes you want to cook, "Add" picks one.
 * Tap a recipe to open it.
 */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun PlanScreen(
    viewModel: PlanViewModel,
    shopping: ShoppingViewModel,
    backup: BackupService,
    initialTab: Int,
    onBack: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
    onSpin: () -> Unit,
) {
    val planned by viewModel.planned.collectAsStateWithLifecycle()
    val pager = rememberPagerState(initialPage = initialTab.coerceIn(0, 1)) { 2 }
    val tab = pager.targetPage
    val scope = rememberCoroutineScope()
    val sharer = rememberRecipeSharer(backup)
    val shoppingItems by shopping.items.collectAsStateWithLifecycle()
    val labels = unitLabels()
    val shareTitle = stringResource(Res.string.shopping_title)
    val snackbar = remember { SnackbarHostState() }
    // Removed something from the shopping list: a few seconds to take it back.
    LaunchedEffect(shopping) {
        shopping.removed.collectLatest { gone ->
            val lines = ShoppingList.combine(gone)
            val message = if (lines.size == 1) getString(Res.string.shopping_removed_one, lines.first().name)
            else getString(Res.string.shopping_removed_more, lines.size)
            val result = snackbar.showSnackbar(message, actionLabel = getString(Res.string.undo), duration = SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) shopping.restore(gone)
        }
    }
    var addingTo by rememberSaveable { mutableStateOf<Int?>(null) }
    val today = todayEpochDay()
    val start = viewModel.weekStart

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (tab == 1) Res.string.shopping_title else Res.string.plan_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    if (tab == 0) {
                        IconButton(onClick = onSpin) {
                            Icon(Icons.Filled.Casino, contentDescription = stringResource(Res.string.wheel_title))
                        }
                    } else if (!shoppingItems.isNullOrEmpty()) {
                        IconButton(onClick = {
                            val lines = ShoppingList.combine(shoppingItems.orEmpty()) { labels[it] ?: it }.filter { !it.checked }
                            val text = shareTitle + "\n\n" + lines.joinToString("\n") { l ->
                                "- " + listOf(l.amount, l.name).filter { it.isNotBlank() }.joinToString(" ")
                            }
                            sharer.share(ShareRequest(0, shareTitle, text, null, false, shareTitle)) {}
                        }) {
                            Icon(Icons.Filled.Share, contentDescription = stringResource(Res.string.shopping_share))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
      Column(Modifier.padding(padding).fillMaxSize().readableWidth()) {
        PrimaryTabRow(contentColor = LocalAccent.current, selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
            Tab(selected = tab == 0, onClick = { scope.launch { pager.slideTo(0) } }, text = { Text(stringResource(Res.string.shopping_tab_week)) })
            Tab(selected = tab == 1, onClick = { scope.launch { pager.slideTo(1) } }, text = { Text(stringResource(Res.string.shopping_title)) })
        }
        HorizontalPager(pager, modifier = Modifier.weight(1f)) { page ->
        if (page == 1) {
            ShoppingTab(
                viewModel = shopping,
                weekRecipeIds = planned.orEmpty().map { it.recipeId }.distinct(),
            )
        } else
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    stringResource(Res.string.plan_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            item {
                // Not sure what to cook? The wheel fills a whole week in one go.
                Surface(
                    onClick = onSpin,
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Icon(Icons.Filled.Casino, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            stringResource(Res.string.plan_spin_card),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = viewModel::previousWeek) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = stringResource(Res.string.plan_previous_week))
                    }
                    Text(
                        stringResource(Res.string.plan_week_of, dayLabel(start, relative = false)),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    if (start != Days.weekStart(today)) {
                        TextButton(onClick = viewModel::thisWeek) { Text(stringResource(Res.string.plan_this_week)) }
                    }
                    IconButton(onClick = viewModel::nextWeek) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = stringResource(Res.string.plan_next_week))
                    }
                }
            }
            viewModel.moving?.let { m ->
                stickyHeader(key = "moving") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
                            Text(stringResource(Res.string.plan_moving, m.title), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = viewModel::cancelMove) {
                                Text(stringResource(Res.string.cancel), color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
            }
            items((0..6).map { start + it }, key = { it }) { day ->
                DayCard(
                    day = day,
                    isToday = day == today,
                    isPast = day < today,
                    meals = planned.orEmpty().filter { it.day == day },
                    moving = viewModel.moving,
                    onAdd = { addingTo = day },
                    onOpen = onOpenRecipe,
                    onRemove = viewModel::remove,
                    onMove = viewModel::startMove,
                    onDropHere = { viewModel.moveTo(day) },
                    onSwap = viewModel::swapWith,
                    modifier = Modifier.animateItem(),
                )
            }
        }
        }
      }
    }

    addingTo?.let { day ->
        RecipePickerSheet(
            viewModel = viewModel,
            title = stringResource(Res.string.plan_add_to, dayLabel(day)),
            onPick = { id ->
                viewModel.add(day, id)
                addingTo = null
                viewModel.pickerQuery = ""
            },
            onDismiss = {
                addingTo = null
                viewModel.pickerQuery = ""
            },
        )
    }
}

@Composable
private fun DayCard(
    day: Int,
    isToday: Boolean,
    isPast: Boolean,
    meals: List<PlannedMeal>,
    moving: PlannedMeal?,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onMove: (PlannedMeal) -> Unit,
    onDropHere: () -> Unit,
    onSwap: (PlannedMeal) -> Unit,
    modifier: Modifier = Modifier,
) {
    // While moving, a whole day is a target: tap it to move the recipe there.
    val target = moving != null && meals.none { it.id == moving.id }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (isToday) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = if (target) BorderStroke(2.dp, LocalAccent.current) else null,
        modifier = modifier.fillMaxWidth().then(if (target) Modifier.clickable(onClick = onDropHere) else Modifier),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    dayLabel(day),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isToday -> LocalAccent.current
                        isPast -> MaterialTheme.colorScheme.onSurfaceVariant
                        else -> MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f),
                )
                if (moving == null) TextButton(onClick = onAdd) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.plan_add), modifier = Modifier.padding(start = 4.dp))
                }
            }
            // An empty day is one slim line (day + Add), so a whole week fits on screen.
            meals.forEach { meal ->
                val isMoving = moving?.id == meal.id
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isMoving) LocalAccent.current.copy(alpha = 0.18f) else Color.Transparent)
                        .clickable {
                            when {
                                moving == null -> onOpen(meal.recipeId)
                                isMoving -> onMove(meal)   // tap again: stop moving
                                else -> onSwap(meal)
                            }
                        },
                ) {
                    RecipeImage(
                        photoPath = meal.photoPath,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                    )
                    Text(
                        meal.title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 12.dp).weight(1f),
                    )
                    if (meal.vegetarian) VegetarianMark(Modifier.padding(horizontal = 6.dp), size = 18.dp)
                    IconButton(onClick = { onMove(meal) }) {
                        Icon(
                            Icons.Filled.SwapVert,
                            contentDescription = stringResource(Res.string.plan_move, meal.title),
                            tint = if (isMoving) LocalAccent.current else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { onRemove(meal.id) }) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = stringResource(Res.string.plan_remove, meal.title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipePickerSheet(viewModel: PlanViewModel, title: String, onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val recipes by viewModel.pickerRecipes.collectAsStateWithLifecycle()
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        // Always the same height, so the sheet doesn't jump while you search.
        Column(Modifier.fillMaxHeight(0.9f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
            OutlinedTextField(
                value = viewModel.pickerQuery,
                onValueChange = { viewModel.pickerQuery = it },
                placeholder = { Text(stringResource(Res.string.search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth(),
            )
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
                items(recipes, key = { it.id }) { recipe ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { onPick(recipe.id) }.padding(vertical = 4.dp),
                    ) {
                        RecipeImage(
                            photoPath = recipe.photoPath,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                        )
                        Text(
                            recipe.title,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 12.dp).weight(1f),
                        )
                        if (recipe.vegetarian) VegetarianMark(Modifier.padding(horizontal = 6.dp), size = 18.dp)
                    }
                }
            }
        }
    }
}
