package io.github.stableboy1.cookbook.ui.home

import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.State
import io.github.stableboy1.cookbook.ui.components.CardCorners
import androidx.compose.runtime.SideEffect
import io.github.stableboy1.cookbook.ui.components.justSavedGlow
import io.github.stableboy1.cookbook.ui.components.Motion
import io.github.stableboy1.cookbook.ui.components.LocalNavAnimation
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.data.RecipeCollection
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.data.ViewMode
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.app_title
import io.github.stableboy1.cookbook.resources.backup_later
import io.github.stableboy1.cookbook.resources.backup_now
import io.github.stableboy1.cookbook.resources.backup_reminder
import io.github.stableboy1.cookbook.resources.clear_filter
import io.github.stableboy1.cookbook.resources.favorite
import io.github.stableboy1.cookbook.resources.home_no_results
import io.github.stableboy1.cookbook.resources.search_clear
import io.github.stableboy1.cookbook.resources.search_placeholder
import io.github.stableboy1.cookbook.resources.settings_title
import io.github.stableboy1.cookbook.resources.show_as_grid
import io.github.stableboy1.cookbook.resources.show_as_list
import io.github.stableboy1.cookbook.resources.show_3_per_row
import io.github.stableboy1.cookbook.timer.TimerManager
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.TimePill
import io.github.stableboy1.cookbook.ui.components.VegetarianMark
import io.github.stableboy1.cookbook.ui.components.formatMinutes
import io.github.stableboy1.cookbook.ui.components.pressFeedback
import io.github.stableboy1.cookbook.ui.components.readableWidth
import io.github.stableboy1.cookbook.ui.components.sharedRecipePhoto
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import io.github.stableboy1.cookbook.ui.timer.RunningTimers
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddRecipe: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
    onSettings: () -> Unit,
    feedCount: Int,
    onFeed: () -> Unit,
    friendsCount: Int,
    onFriends: () -> Unit,
    timers: TimerManager,
    onPlan: () -> Unit,
    onOpenDraft: (recipeId: Long) -> Unit,
    onShopping: () -> Unit,
    onTryDemo: () -> Unit = {},
    onImportLink: () -> Unit = {},
) {
    val shoppingOpen by viewModel.shoppingOpen.collectAsStateWithLifecycle()
    var pickingFor by remember { mutableStateOf<RecipeCollection?>(null) }
    pickingFor?.let { c -> CollectionPickerSheet(c, viewModel) { pickingFor = null } }
    val runningTimers by timers.timers.collectAsStateWithLifecycle()
    val recipes by viewModel.recipes.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val backupReminder by viewModel.backupReminder.collectAsStateWithLifecycle()
    val collections by viewModel.collections.collectAsStateWithLifecycle()
    val lastOpened by viewModel.lastOpened.collectAsStateWithLifecycle()
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val filter = viewModel.filter
    var showFilters by remember { mutableStateOf(false) }
    var naming by remember { mutableStateOf<RecipeCollection?>(null) }
    var newCollection by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<RecipeCollection?>(null) }

    // A new sort order or filter starts at the top of the list (not wherever the old first item went).
    // Coming back from a recipe is not a new filter: the list stays where it was.
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val compactState = rememberLazyGridState()
    // Another layout starts at the recipe that is on top now, instead of where that layout was last time.
    var topRecipe by remember { mutableStateOf(0) }
    val switchLayout = {
        val row = when (viewMode) {
            ViewMode.LIST -> listState.topRow()
            ViewMode.GRID3 -> compactState.topRow()
            else -> gridState.topRow()
        }
        if (topRecipe !in row) topRecipe = row.first
        if (viewMode != ViewMode.LIST) listState.requestScrollToItem(topRecipe)
        if (viewMode != ViewMode.GRID3) compactState.requestScrollToItem(topRecipe)
        if (viewMode == ViewMode.LIST || viewMode == ViewMode.GRID3) gridState.requestScrollToItem(topRecipe)
        viewModel.toggleViewMode()
    }
    var scrollToTop by remember { mutableStateOf(false) }
    val filterKey = filter.copy(query = "") to sort
    LaunchedEffect(filterKey) { if (viewModel.filterChanged(filterKey)) scrollToTop = true }
    LaunchedEffect(recipes) {
        if (scrollToTop && recipes != null) {
            listState.scrollToItem(0)
            gridState.scrollToItem(0)
            compactState.scrollToItem(0)
            scrollToTop = false
        }
    }

    // Selected tags that no longer exist (last recipe removed, or deleted in Manage tags) are dropped.
    LaunchedEffect(tags) { viewModel.dropMissingTags(tags) }
    LaunchedEffect(collections) { viewModel.dropMissingCollection(collections) }

    // Scrolling down the recipes slides the bottom away; at the top of the list it's always there.
    val density = LocalDensity.current
    val barScroll = remember(density) { HomeBarScroll(with(density) { 24.dp.toPx() }) }
    val barHidden by remember(barScroll) {
        derivedStateOf {
            barScroll.hidden && !recipes.isNullOrEmpty() && when (viewMode) {
                ViewMode.GRID -> gridState.canScrollBackward
                ViewMode.GRID3 -> compactState.canScrollBackward
                else -> listState.canScrollBackward
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    // Same font as the tags (Nunito Sans), just bigger.
                    Text(
                        stringResource(Res.string.app_title),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = MaterialTheme.typography.headlineSmall.fontSize,
                            lineHeight = MaterialTheme.typography.headlineSmall.lineHeight,
                            fontWeight = FontWeight.Bold,
                        ),
                        // Narrow phones (e.g. iPhone, 393 pt): shrink a little instead of wrapping.
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 17.sp, maxFontSize = MaterialTheme.typography.headlineSmall.fontSize),
                    )
                },
                actions = {
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = stringResource(Res.string.settings_title))
                    }
                },
                expandedHeight = 54.dp,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            HomeBar(
                hidden = barHidden,
                shoppingCount = shoppingOpen,
                feedCount = feedCount,
                friendsCount = friendsCount,
                onWeek = onPlan,
                onShopping = onShopping,
                onAddRecipe = onAddRecipe,
                onFeed = onFeed,
                onFriends = onFriends,
                timers = { RunningTimers(runningTimers, timers) },
            )
        },
    ) { padding ->
        // The recipes scroll behind the bottom; its height is only extra room at the end of the list.
        val direction = LocalLayoutDirection.current
        val bottom = padding.calculateBottomPadding() + 8.dp
        Column(
            Modifier
                .padding(
                    start = padding.calculateStartPadding(direction),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(direction),
                )
                .fillMaxSize()
                .nestedScroll(barScroll),
        ) {
            SearchField(viewModel.query, viewModel::onQueryChange, viewMode, onToggleViewMode = switchLayout)
            TagSuggestions(viewModel.query, tags, filter.tagIds) { id ->
                viewModel.toggleTag(id)
                viewModel.onQueryChange("")
            }
            CollectionRow(
                filter = filter,
                collections = collections,
                onFilter = { showFilters = true },
                onFavorites = viewModel::toggleFavorites,
                onCollection = viewModel::selectCollection,
                onNewCollection = { newCollection = true },
                onRename = { naming = it },
                onDelete = { deleting = it },
            )
            // A collection is open: pick recipes to put in it (or take out).
            val openCollection = collections.firstOrNull { it.id == filter.collectionId }
            AnimatedVisibility(openCollection != null) {
                // Keeps the last collection while the row slides away.
                var shown by remember { mutableStateOf<RecipeCollection?>(null) }
                openCollection?.let { shown = it }
                shown?.let { c ->
                    OpenCollectionRow(c, onPick = { pickingFor = c }, onRename = { naming = c }, onDelete = { deleting = c })
                }
            }
            AnimatedVisibility(filter.sheetCount > 0) {
                ActiveFilters(
                    filter = filter,
                    tags = tags,
                    onVegetarian = viewModel::toggleVegetarian,
                    onRating = viewModel::setMinRating,
                    onDifficulty = viewModel::toggleDifficulty,
                    onTime = viewModel::setMaxTime,
                    onTag = viewModel::toggleTag,
                    onClear = viewModel::clearChips,
                )
            }
            draft?.let { d ->
                DraftCard(d, onContinue = { onOpenDraft(d.recipeId) }, onDiscard = viewModel::discardDraft)
            }
            val continueWith = lastOpened
            AnimatedVisibility(
                continueWith != null && filter.query.isBlank() && filter.count == 0 && filter.collectionId == null,
            ) {
                // Keeps the last recipe while it slides away.
                var shown by remember { mutableStateOf<RecipeSummary?>(null) }
                continueWith?.let { shown = it }
                shown?.let { r -> ContinueCard(r, onOpen = { onOpenRecipe(r.id) }, onClose = viewModel::closeContinue) }
            }
            AnimatedVisibility(backupReminder != null) {
                // Keeps the last number while it slides away.
                var shown by remember { mutableStateOf(0) }
                backupReminder?.let { shown = it }
                BackupReminder(shown, onBackup = onSettings, onLater = viewModel::snoozeBackupReminder)
            }
            val list = recipes
            val arrival = rememberHomeArrival(ready = list != null && viewMode != null)
            SideEffect {
                CardCorners.onHome = when (viewMode) {
                    ViewMode.GRID3 -> CardCorners.ALL
                    ViewMode.LIST -> CardCorners.LEFT
                    else -> CardCorners.TOP
                }
            }
            when {
                list == null || viewMode == null -> Unit
                list.isEmpty() && filter.query.isBlank() && filter.count == 0 && filter.collectionId == null ->
                    Box(Modifier.padding(bottom = bottom)) { EmptyCookbook(onTryDemo = onTryDemo, onImportLink = onImportLink) }
                list.isEmpty() -> NoResults(onClear = {
                    viewModel.onQueryChange("")
                    viewModel.clearChips()
                    viewModel.selectCollection(null)
                })
                // Switching layout: the old one fades out, and only then the new one fades in. Nothing moves,
                // and the two are never seen at the same time.
                else -> AnimatedContent(
                    targetState = viewMode,
                    transitionSpec = {
                        fadeIn(tween(LAYOUT_ARRIVES, delayMillis = LAYOUT_LEAVES, easing = LinearEasing))
                            .togetherWith(fadeOut(tween(LAYOUT_LEAVES, easing = LinearEasing)))
                            .using(null)
                    },
                    modifier = Modifier.fillMaxSize(),
                ) { mode ->
                    val navAnimation = LocalNavAnimation.current
                    // Both layouts hold the same photos for a moment: they must not fly to each other.
                    CompositionLocalProvider(LocalNavAnimation provides navAnimation.takeUnless { transition.isRunning }) {
                        when (mode) {
                            ViewMode.GRID -> RecipeGrid(list, gridState, arrival, bottom, viewModel::readAhead, onOpenRecipe)
                            ViewMode.GRID3 -> CompactGrid(list, compactState, arrival, bottom, viewModel::readAhead, onOpenRecipe)
                            else -> RecipeList(list, listState, arrival, bottom, viewModel::readAhead, onOpenRecipe)
                        }
                    }
                }
            }
        }
    }

    if (showFilters) {
        FilterSheet(
            filter = filter,
            tags = tags,
            sort = sort,
            resultCount = recipes?.size,
            onVegetarian = viewModel::toggleVegetarian,
            onRating = viewModel::setMinRating,
            onDifficulty = viewModel::toggleDifficulty,
            onTime = viewModel::setMaxTime,
            onTag = viewModel::toggleTag,
            onSort = viewModel::setSort,
            onClear = viewModel::clearChips,
            onDismiss = { showFilters = false },
        )
    }
    if (newCollection) {
        CollectionNameDialog(
            initial = null,
            onSave = { viewModel.createCollection(it); newCollection = false },
            onDismiss = { newCollection = false },
        )
    }
    naming?.let { c ->
        CollectionNameDialog(
            initial = c.name,
            onSave = { viewModel.renameCollection(c.id, it); naming = null },
            onDismiss = { naming = null },
        )
    }
    deleting?.let { c ->
        DeleteCollectionDialog(
            name = c.name,
            onDelete = { viewModel.deleteCollection(c.id); deleting = null },
            onDismiss = { deleting = null },
        )
    }
}

/** "12 new recipes since your last backup": photos only live on this phone. */
@Composable
private fun BackupReminder(count: Int, onBackup: () -> Unit, onLater: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
            Icon(Icons.Outlined.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(
                stringResource(Res.string.backup_reminder, count),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            TextButton(onClick = onLater) { Text(stringResource(Res.string.backup_later)) }
            TextButton(onClick = onBackup) { Text(stringResource(Res.string.backup_now)) }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, viewMode: ViewMode?, onToggleViewMode: () -> Unit) {
    val focusManager = LocalFocusManager.current
    Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 4.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = { Text(stringResource(Res.string.search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = {
                Row {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.search_clear))
                        }
                    }
                    Spacer(Modifier.width(LayoutButtonRoom))
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            shape = CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        // On top of the field instead of inside it: in the web app a tap inside opens the keyboard.
        if (viewMode != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.CenterEnd).width(LayoutButtonRoom),
            ) {
                VerticalDivider(Modifier.height(26.dp))
                // Each tap goes 2 per row -> 3 per row -> list -> 2 per row (remembered).
                // No ripple: the whole list answers the tap, a grey circle on top of that only flickers.
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp)
                        .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onToggleViewMode),
                ) {
                    Icon(
                        imageVector = when (viewMode) {
                            ViewMode.GRID -> Icons.Outlined.GridView
                            ViewMode.GRID3 -> Icons.Outlined.Apps
                            else -> Icons.AutoMirrored.Outlined.ViewList
                        },
                        contentDescription = stringResource(
                            when (viewMode) {
                                ViewMode.GRID -> Res.string.show_3_per_row
                                ViewMode.GRID3 -> Res.string.show_as_list
                                else -> Res.string.show_as_grid
                            },
                        ),
                        tint = LocalAccent.current,
                    )
                }
            }
        }
    }
}

/** How long the old layout takes to fade out, and after that the new one to fade in. */
private const val LAYOUT_LEAVES = 220
private const val LAYOUT_ARRIVES = 320

/** The recipes in the top row (the row below it when that one is mostly scrolled away). */
private fun LazyGridState.topRow(): IntRange {
    if (!canScrollBackward) return 0..0
    val items = layoutInfo.visibleItemsInfo
    val first = items.firstOrNull { it.offset.y + it.size.height / 2 >= 0 } ?: return 0..0
    return first.index..items.last { it.offset.y == first.offset.y }.index
}

private fun LazyListState.topRow(): IntRange {
    if (!canScrollBackward) return 0..0
    val first = layoutInfo.visibleItemsInfo.firstOrNull { it.offset + it.size / 2 >= 0 }?.index ?: 0
    return first..first
}

/** The moment a finger lands on a card, before it is a tap: time to read the recipe. */
private fun Modifier.onFirstTouch(action: () -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        action()
    }
}

/** Room at the end of the search bar for the grid/list button. */
private val LayoutButtonRoom = 55.dp

@Composable
private fun RecipeGrid(recipes: List<RecipeSummary>, state: LazyGridState, arrival: State<Float>, bottom: Dp, onTouch: (Long) -> Unit, onOpen: (Long) -> Unit) {
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = 156.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottom),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(recipes, key = { _, it -> it.id }) { index, recipe ->
            val press = remember { MutableInteractionSource() }
            Card(
                onClick = { onOpen(recipe.id) },
                modifier = Modifier.animateItem().arriving(arrival, index).justSavedGlow(recipe.id, MaterialTheme.shapes.medium)
                    .pressFeedback(press, inList = true).onFirstTouch { onTouch(recipe.id) },
                interactionSource = press,
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, hoveredElevation = 6.dp),
            ) {
                Box(Modifier.sharedRecipePhoto(recipe.id, CardCorners.TOP)) {
                    RecipeImage(
                        photoPath = recipe.photoPath,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.2f),
                    )
                    if (recipe.isFavorite) FavoriteBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
                    if (recipe.vegetarian) VegetarianBadge(Modifier.align(Alignment.TopStart).padding(8.dp))
                    recipe.totalMinutes?.let { TimePill(it, Modifier.align(Alignment.BottomStart).padding(8.dp)) }
                }
                Column(Modifier.padding(horizontal = 12.dp, vertical = 7.dp)) {
                    Text(
                        recipe.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 21.sp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (recipe.tags.isNotEmpty()) {
                        Text(
                            recipe.tags.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 1.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 3 per row: square photos with the title under them, to see many recipes at once. */
@Composable
private fun CompactGrid(recipes: List<RecipeSummary>, state: LazyGridState, arrival: State<Float>, bottom: Dp, onTouch: (Long) -> Unit, onOpen: (Long) -> Unit) {
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = 100.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottom),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(recipes, key = { _, it -> it.id }) { index, recipe ->
            val press = remember { MutableInteractionSource() }
            Column(
                Modifier
                    .animateItem()
                    .arriving(arrival, index)
                    .onFirstTouch { onTouch(recipe.id) }
                    .clickable(interactionSource = press, indication = null) { onOpen(recipe.id) }
                    .pressFeedback(press, inList = true),
            ) {
                Box(Modifier.justSavedGlow(recipe.id, MaterialTheme.shapes.medium).sharedRecipePhoto(recipe.id, CardCorners.ALL).clip(MaterialTheme.shapes.medium)) {
                    RecipeImage(
                        photoPath = recipe.photoPath,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    )
                    if (recipe.isFavorite) FavoriteBadge(Modifier.align(Alignment.TopEnd).padding(4.dp))
                }
                Text(
                    recipe.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 2.dp, top = 4.dp, end = 2.dp, bottom = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun RecipeList(recipes: List<RecipeSummary>, state: LazyListState, arrival: State<Float>, bottom: Dp, onTouch: (Long) -> Unit, onOpen: (Long) -> Unit) {
    LazyColumn(
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottom),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().readableWidth(840.dp),
    ) {
        itemsIndexed(recipes, key = { _, it -> it.id }) { index, recipe ->
            val press = remember { MutableInteractionSource() }
            Card(
                onClick = { onOpen(recipe.id) },
                modifier = Modifier.animateItem().arriving(arrival, index).justSavedGlow(recipe.id, MaterialTheme.shapes.medium)
                    .pressFeedback(press, inList = true).onFirstTouch { onTouch(recipe.id) },
                interactionSource = press,
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, hoveredElevation = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RecipeImage(
                        photoPath = recipe.photoPath,
                        contentDescription = null,
                        modifier = Modifier.sharedRecipePhoto(recipe.id, CardCorners.LEFT).size(84.dp),
                    )
                    Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                        Text(
                            recipe.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        recipe.totalMinutes?.let { minutes ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                                Icon(Icons.Outlined.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                                Text(
                                    formatMinutes(minutes),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 4.dp),
                                )
                            }
                        }
                    }
                    if (recipe.vegetarian) VegetarianMark(Modifier.padding(end = if (recipe.isFavorite) 8.dp else 16.dp), size = 20.dp)
                    if (recipe.isFavorite) {
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = stringResource(Res.string.favorite),
                            tint = LocalAccent.current,
                            modifier = Modifier.padding(end = 16.dp).size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteBadge(modifier: Modifier = Modifier) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = modifier) {
        Icon(
            Icons.Filled.Favorite,
            contentDescription = stringResource(Res.string.favorite),
            tint = LocalAccent.current,
            modifier = Modifier.padding(6.dp).size(16.dp),
        )
    }
}

@Composable
private fun VegetarianBadge(modifier: Modifier = Modifier) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerLowest, modifier = modifier) {
        VegetarianMark(Modifier.padding(6.dp), size = 16.dp)
    }
}

@Composable
private fun NoResults(onClear: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth().padding(32.dp),
    ) {
        Text(
            stringResource(Res.string.home_no_results),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onClear, modifier = Modifier.padding(top = 8.dp).height(48.dp)) {
            Text(stringResource(Res.string.clear_filter))
        }
    }
}
