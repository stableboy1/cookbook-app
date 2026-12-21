package io.github.stableboy1.cookbook.ui.home

import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.State
import io.github.stableboy1.cookbook.ui.components.LocalSwitchingLayout
import io.github.stableboy1.cookbook.ui.components.CardCorners
import androidx.compose.runtime.SideEffect
import io.github.stableboy1.cookbook.ui.components.sharedElement
import io.github.stableboy1.cookbook.ui.components.justSavedGlow
import io.github.stableboy1.cookbook.ui.components.Motion
import io.github.stableboy1.cookbook.ui.components.LocalNavAnimation
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.data.RecipeCollection
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.data.Tag
import io.github.stableboy1.cookbook.data.ViewMode
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.add_recipe
import io.github.stableboy1.cookbook.resources.app_title
import io.github.stableboy1.cookbook.resources.backup_later
import io.github.stableboy1.cookbook.resources.backup_now
import io.github.stableboy1.cookbook.resources.backup_reminder
import io.github.stableboy1.cookbook.resources.clear_filter
import io.github.stableboy1.cookbook.resources.favorite
import io.github.stableboy1.cookbook.resources.feed_news_badge
import io.github.stableboy1.cookbook.resources.feed_title
import io.github.stableboy1.cookbook.resources.home_empty_body
import io.github.stableboy1.cookbook.resources.home_empty_title
import io.github.stableboy1.cookbook.resources.home_no_results
import io.github.stableboy1.cookbook.resources.plan_title
import io.github.stableboy1.cookbook.resources.search_clear
import io.github.stableboy1.cookbook.resources.search_placeholder
import io.github.stableboy1.cookbook.resources.settings_title
import io.github.stableboy1.cookbook.resources.shopping_title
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
    hasFriendRequests: Boolean,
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
                    IconButton(onClick = onFriends) {
                        BadgedBox(badge = {
                            // The dot pops in with a little bounce when something new arrives.
                            androidx.compose.animation.AnimatedVisibility(
                                hasFriendRequests,
                                enter = scaleIn(spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow)),
                                exit = scaleOut(),
                            ) { Badge() }
                        }) {
                            Icon(
                                Icons.Filled.People,
                                contentDescription = stringResource(
                                    if (hasFriendRequests) Res.string.feed_news_badge else Res.string.feed_title,
                                ),
                            )
                        }
                    }
                    IconButton(onClick = onPlan) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = stringResource(Res.string.plan_title))
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(Res.string.settings_title))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
              Column {
                RunningTimers(runningTimers, timers)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.readableWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    // Shopping list, one tap from Home (count = items still to buy).
                    OutlinedButton(
                        onClick = onShopping,
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(60.dp),
                    ) {
                        BadgedBox(badge = { if (shoppingOpen > 0) Badge { Text(if (shoppingOpen > 99) "99+" else "$shoppingOpen") } }) {
                            Icon(Icons.Filled.ShoppingCart, contentDescription = stringResource(Res.string.shopping_title))
                        }
                    }
                    val addPress = remember { MutableInteractionSource() }
                    Button(
                        onClick = onAddRecipe,
                        shape = MaterialTheme.shapes.large,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        interactionSource = addPress,
                        modifier = Modifier.weight(1f).height(60.dp).pressFeedback(addPress, lift = false),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(Res.string.add_recipe),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = MaterialTheme.typography.titleSmall.fontSize),
                        )
                    }
                    // Layout: each tap goes 2 per row -> 3 per row -> list -> 2 per row (remembered).
                    if (viewMode != null) {
                        FilledTonalButton(
                            onClick = viewModel::toggleViewMode,
                            shape = MaterialTheme.shapes.large,
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(60.dp),
                        ) {
                            Icon(
                                imageVector = when (viewMode) {
                                    ViewMode.GRID -> Icons.Filled.GridView
                                    ViewMode.GRID3 -> Icons.Filled.Apps
                                    else -> Icons.AutoMirrored.Filled.ViewList
                                },
                                contentDescription = stringResource(
                                    when (viewMode) {
                                        ViewMode.GRID -> Res.string.show_3_per_row
                                        ViewMode.GRID3 -> Res.string.show_as_list
                                        else -> Res.string.show_as_grid
                                    },
                                ),
                            )
                        }
                    }
                }
              }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SearchField(query = viewModel.query, onQueryChange = viewModel::onQueryChange)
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
                list.isEmpty() && filter.query.isBlank() && filter.count == 0 && filter.collectionId == null -> EmptyCookbook(onTryDemo = onTryDemo, onImportLink = onImportLink)
                list.isEmpty() -> NoResults(onClear = {
                    viewModel.onQueryChange("")
                    viewModel.clearChips()
                    viewModel.selectCollection(null)
                })
                // Switching view: photos and titles glide from the grid into the list and back.
                else -> AnimatedContent(
                    targetState = viewMode,
                    transitionSpec = { fadeIn(tween(Motion.MEDIUM)).togetherWith(fadeOut(tween(Motion.MEDIUM))).using(null) },
                    modifier = Modifier.fillMaxSize(),
                ) { mode ->
                    val navAnimation = LocalNavAnimation.current
                    val switching = transition.isRunning
                    CompositionLocalProvider(
                        LocalNavAnimation provides if (switching) this else navAnimation,
                        LocalSwitchingLayout provides switching,
                    ) {
                        when (mode) {
                            ViewMode.GRID -> RecipeGrid(list, gridState, arrival, onOpenRecipe)
                            ViewMode.GRID3 -> CompactGrid(list, compactState, arrival, onOpenRecipe)
                            else -> RecipeList(list, listState, arrival, onOpenRecipe)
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
            Icon(Icons.Filled.Backup, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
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
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text(stringResource(Res.string.search_placeholder), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.search_clear))
                }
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

@Composable
private fun RecipeGrid(recipes: List<RecipeSummary>, state: LazyGridState, arrival: State<Float>, onOpen: (Long) -> Unit) {
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = 156.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        itemsIndexed(recipes, key = { _, it -> it.id }) { index, recipe ->
            val press = remember { MutableInteractionSource() }
            Card(
                onClick = { onOpen(recipe.id) },
                modifier = Modifier.animateItem().arriving(arrival, index).justSavedGlow(recipe.id, MaterialTheme.shapes.medium).pressFeedback(press),
                interactionSource = press,
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, hoveredElevation = 6.dp),
            ) {
                Box(Modifier.sharedRecipePhoto(recipe.id, CardCorners.TOP)) {
                    RecipeImage(
                        photoPath = recipe.photoPath,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    )
                    if (recipe.isFavorite) FavoriteBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
                    if (recipe.vegetarian) VegetarianBadge(Modifier.align(Alignment.TopStart).padding(8.dp))
                    recipe.totalMinutes?.let { TimePill(it, Modifier.align(Alignment.BottomStart).padding(8.dp)) }
                }
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        recipe.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.sharedElement("home-title-${recipe.id}"),
                    )
                    if (recipe.tags.isNotEmpty()) {
                        Text(
                            recipe.tags.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 3 per row: square photos with the title under them, to see many recipes at once. */
@Composable
private fun CompactGrid(recipes: List<RecipeSummary>, state: LazyGridState, arrival: State<Float>, onOpen: (Long) -> Unit) {
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = 100.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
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
                    .clickable(interactionSource = press, indication = null) { onOpen(recipe.id) }
                    .pressFeedback(press),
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
                    modifier = Modifier.padding(start = 2.dp, top = 4.dp, end = 2.dp, bottom = 2.dp).sharedElement("home-title-${recipe.id}"),
                )
            }
        }
    }
}

@Composable
private fun RecipeList(recipes: List<RecipeSummary>, state: LazyListState, arrival: State<Float>, onOpen: (Long) -> Unit) {
    LazyColumn(
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().readableWidth(840.dp),
    ) {
        itemsIndexed(recipes, key = { _, it -> it.id }) { index, recipe ->
            val press = remember { MutableInteractionSource() }
            Card(
                onClick = { onOpen(recipe.id) },
                modifier = Modifier.animateItem().arriving(arrival, index).justSavedGlow(recipe.id, MaterialTheme.shapes.medium).pressFeedback(press),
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
                            modifier = Modifier.sharedElement("home-title-${recipe.id}"),
                        )
                        recipe.totalMinutes?.let { minutes ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                                Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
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
