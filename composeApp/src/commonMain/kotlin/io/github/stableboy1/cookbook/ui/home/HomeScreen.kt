package io.github.stableboy1.cookbook.ui.home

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.RecipeSort
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.data.Tag
import io.github.stableboy1.cookbook.data.ViewMode
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.add_recipe
import io.github.stableboy1.cookbook.resources.app_title
import io.github.stableboy1.cookbook.resources.export_done
import io.github.stableboy1.cookbook.resources.export_failed
import io.github.stableboy1.cookbook.resources.import_done
import io.github.stableboy1.cookbook.resources.import_done_skipped
import io.github.stableboy1.cookbook.resources.import_failed
import io.github.stableboy1.cookbook.resources.menu_export
import io.github.stableboy1.cookbook.resources.menu_import
import io.github.stableboy1.cookbook.resources.clear_filter
import io.github.stableboy1.cookbook.resources.clear_tags
import io.github.stableboy1.cookbook.resources.menu_dark_mode
import io.github.stableboy1.cookbook.resources.menu_sort
import io.github.stableboy1.cookbook.resources.sort_a_to_z
import io.github.stableboy1.cookbook.resources.sort_favorites_first
import io.github.stableboy1.cookbook.resources.sort_newest_first
import io.github.stableboy1.cookbook.resources.favorite
import io.github.stableboy1.cookbook.resources.filter_favorites
import io.github.stableboy1.cookbook.resources.home_empty_body
import io.github.stableboy1.cookbook.resources.home_empty_title
import io.github.stableboy1.cookbook.resources.home_no_results
import io.github.stableboy1.cookbook.resources.menu
import io.github.stableboy1.cookbook.resources.menu_manage_tags
import io.github.stableboy1.cookbook.resources.search_clear
import io.github.stableboy1.cookbook.resources.search_placeholder
import io.github.stableboy1.cookbook.resources.show_as_grid
import io.github.stableboy1.cookbook.resources.show_as_list
import io.github.stableboy1.cookbook.platform.BackupLauncher
import io.github.stableboy1.cookbook.platform.BackupResult
import io.github.stableboy1.cookbook.platform.rememberBackupLauncher
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    backup: BackupService,
    onAddRecipe: () -> Unit,
    onOpenRecipe: (Long) -> Unit,
    onManageTags: () -> Unit,
) {
    val recipes by viewModel.recipes.collectAsStateWithLifecycle()
    val tags by viewModel.tags.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backupLauncher = rememberBackupLauncher(backup) { result ->
        scope.launch {
            val message = when (result) {
                is BackupResult.Exported -> getString(Res.string.export_done, result.count)
                is BackupResult.Imported ->
                    if (result.skipped == 0) {
                        getString(Res.string.import_done, result.imported)
                    } else {
                        getString(Res.string.import_done_skipped, result.imported, result.skipped)
                    }
                BackupResult.ExportFailed -> getString(Res.string.export_failed)
                BackupResult.ImportFailed -> getString(Res.string.import_failed)
            }
            snackbar.showSnackbar(message)
        }
    }

    // A new sort order or filter starts at the top of the list (not wherever the old first item went).
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var scrollToTop by remember { mutableStateOf(false) }
    LaunchedEffect(sort, viewModel.selectedTags, viewModel.favoritesOnly) { scrollToTop = true }
    LaunchedEffect(recipes) {
        if (scrollToTop && recipes != null) {
            listState.scrollToItem(0)
            gridState.scrollToItem(0)
            scrollToTop = false
        }
    }

    // Selected tags that no longer exist (last recipe removed, or deleted in Manage tags) are dropped.
    LaunchedEffect(tags) { viewModel.dropMissingTags(tags) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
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
                    )
                },
                actions = {
                    if (viewMode != null) {
                        val isGrid = viewMode == ViewMode.GRID
                        IconButton(onClick = viewModel::toggleViewMode) {
                            Icon(
                                imageVector = if (isGrid) Icons.AutoMirrored.Filled.ViewList else Icons.Filled.GridView,
                                contentDescription = stringResource(if (isGrid) Res.string.show_as_list else Res.string.show_as_grid),
                            )
                        }
                    }
                    OverflowMenu(
                        backup = backupLauncher,
                        sort = sort,
                        onSort = viewModel::setSort,
                        darkMode = darkMode,
                        onDarkMode = viewModel::setDarkMode,
                        onManageTags = onManageTags,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.background) {
                Button(
                    onClick = onAddRecipe,
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .fillMaxWidth()
                        .height(60.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.add_recipe), style = MaterialTheme.typography.titleSmall)
                }
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            SearchField(query = viewModel.query, onQueryChange = viewModel::onQueryChange)
            FilterChips(
                tags = tags,
                favoritesOnly = viewModel.favoritesOnly,
                selectedTags = viewModel.selectedTags,
                onFavorites = viewModel::toggleFavorites,
                onTag = viewModel::toggleTag,
            )
            if (viewModel.hasChipFilter) {
                ClearTagsRow(onClear = viewModel::clearChips)
            }
            val list = recipes
            when {
                list == null || viewMode == null -> Unit
                list.isEmpty() && viewModel.query.isBlank() && !viewModel.hasChipFilter -> EmptyState()
                list.isEmpty() -> NoResults(onClear = {
                    viewModel.onQueryChange("")
                    viewModel.clearChips()
                })
                viewMode == ViewMode.GRID -> RecipeGrid(list, gridState, onOpenRecipe)
                else -> RecipeList(list, listState, onOpenRecipe)
            }
        }
    }
}

@Composable
private fun OverflowMenu(
    backup: BackupLauncher,
    sort: RecipeSort,
    onSort: (RecipeSort) -> Unit,
    darkMode: Boolean,
    onDarkMode: (Boolean) -> Unit,
    onManageTags: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.menu))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            Text(
                stringResource(Res.string.menu_sort),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
            )
            listOf(
                RecipeSort.FAVORITES_FIRST to Res.string.sort_favorites_first,
                RecipeSort.NEWEST_FIRST to Res.string.sort_newest_first,
                RecipeSort.A_TO_Z to Res.string.sort_a_to_z,
            ).forEach { (option, label) ->
                DropdownMenuItem(
                    text = { Text(stringResource(label)) },
                    leadingIcon = { RadioButton(selected = sort == option, onClick = null) },
                    onClick = {
                        open = false
                        onSort(option)
                    },
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.menu_dark_mode)) },
                leadingIcon = { Icon(Icons.Filled.DarkMode, contentDescription = null) },
                trailingIcon = { Switch(checked = darkMode, onCheckedChange = null) },
                onClick = {
                    open = false
                    onDarkMode(!darkMode)
                },
            )
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.menu_manage_tags)) },
                leadingIcon = { Icon(Icons.Filled.Sell, contentDescription = null) },
                onClick = {
                    open = false
                    onManageTags()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.menu_export)) },
                leadingIcon = { Icon(Icons.Filled.Upload, contentDescription = null) },
                onClick = {
                    open = false
                    backup.exportRecipes()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.menu_import)) },
                leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null) },
                onClick = {
                    open = false
                    backup.importRecipes()
                },
            )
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
        placeholder = { Text(stringResource(Res.string.search_placeholder)) },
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
private fun FilterChips(
    tags: List<Tag>,
    favoritesOnly: Boolean,
    selectedTags: Set<Long>,
    onFavorites: () -> Unit,
    onTag: (Long) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "favorites") {
            FilterChip(
                selected = favoritesOnly,
                onClick = onFavorites,
                label = { Text(stringResource(Res.string.filter_favorites)) },
                leadingIcon = {
                    Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
                },
                colors = chipColors(),
                modifier = Modifier.height(40.dp),
            )
        }
        items(tags, key = { it.id }) { tag ->
            FilterChip(
                selected = tag.id in selectedTags,
                onClick = { onTag(tag.id) },
                label = { Text(tag.name) },
                colors = chipColors(),
                modifier = Modifier.height(40.dp),
            )
        }
    }
}

/** Shown while any chip is selected: one tap brings back all recipes. */
@Composable
private fun ClearTagsRow(onClear: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.End,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
    ) {
        TextButton(onClick = onClear, modifier = Modifier.height(40.dp)) {
            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.clear_tags))
        }
    }
}

@Composable
private fun chipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
    iconColor = LocalAccent.current,
)

@Composable
private fun RecipeGrid(recipes: List<RecipeSummary>, state: LazyGridState, onOpen: (Long) -> Unit) {
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = 156.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(recipes, key = { it.id }) { recipe ->
            Card(
                onClick = { onOpen(recipe.id) },
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Box {
                    RecipeImage(
                        photoPath = recipe.photoPath,
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    )
                    if (recipe.isFavorite) FavoriteBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
                }
                Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Text(
                        recipe.title,
                        style = MaterialTheme.typography.titleMedium,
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
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeList(recipes: List<RecipeSummary>, state: LazyListState, onOpen: (Long) -> Unit) {
    LazyColumn(
        state = state,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(recipes, key = { it.id }) { recipe ->
            Card(
                onClick = { onOpen(recipe.id) },
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RecipeImage(
                        photoPath = recipe.photoPath,
                        contentDescription = null,
                        modifier = Modifier.size(84.dp),
                    )
                    Text(
                        recipe.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                    )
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
private fun EmptyState() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(32.dp),
    ) {
        Text(
            stringResource(Res.string.home_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.home_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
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
