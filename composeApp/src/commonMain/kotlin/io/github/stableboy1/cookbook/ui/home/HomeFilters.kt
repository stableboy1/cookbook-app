package io.github.stableboy1.cookbook.ui.home

import io.github.stableboy1.cookbook.resources.more_options
import io.github.stableboy1.cookbook.resources.collection_pick
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import io.github.stableboy1.cookbook.resources.continue_close
import androidx.compose.material3.IconButton
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material.icons.filled.Check
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.data.RecipeCollection
import io.github.stableboy1.cookbook.data.RecipeFilter
import io.github.stableboy1.cookbook.data.RecipeSort
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.data.Tag
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.clear_filters
import io.github.stableboy1.cookbook.resources.collection_create
import io.github.stableboy1.cookbook.resources.collection_delete
import io.github.stableboy1.cookbook.resources.collection_delete_body
import io.github.stableboy1.cookbook.resources.collection_name_hint
import io.github.stableboy1.cookbook.resources.collection_new
import io.github.stableboy1.cookbook.resources.collections_all
import io.github.stableboy1.cookbook.resources.continue_with
import io.github.stableboy1.cookbook.resources.delete
import io.github.stableboy1.cookbook.resources.discard
import io.github.stableboy1.cookbook.resources.draft_continue
import io.github.stableboy1.cookbook.resources.draft_title
import io.github.stableboy1.cookbook.resources.draft_untitled
import io.github.stableboy1.cookbook.resources.difficulty_title
import io.github.stableboy1.cookbook.resources.filter_button
import io.github.stableboy1.cookbook.resources.filter_favorites
import io.github.stableboy1.cookbook.resources.filter_rating
import io.github.stableboy1.cookbook.resources.filter_rating_min
import io.github.stableboy1.cookbook.resources.filter_show
import io.github.stableboy1.cookbook.resources.filter_tags
import io.github.stableboy1.cookbook.resources.filter_tags_search
import io.github.stableboy1.cookbook.resources.filter_title
import io.github.stableboy1.cookbook.resources.menu_sort
import io.github.stableboy1.cookbook.resources.rename
import io.github.stableboy1.cookbook.resources.save
import io.github.stableboy1.cookbook.resources.sort_a_to_z
import io.github.stableboy1.cookbook.resources.sort_best_rated
import io.github.stableboy1.cookbook.resources.sort_quickest
import io.github.stableboy1.cookbook.resources.filter_time
import io.github.stableboy1.cookbook.resources.filter_time_15
import io.github.stableboy1.cookbook.resources.filter_time_30
import io.github.stableboy1.cookbook.resources.filter_time_60
import io.github.stableboy1.cookbook.resources.filter_time_long
import androidx.compose.material.icons.filled.Schedule
import io.github.stableboy1.cookbook.resources.sort_favorites_first
import io.github.stableboy1.cookbook.resources.sort_newest_first
import io.github.stableboy1.cookbook.resources.vegetarian
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.difficultyLabel
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/** Filters in the sheet (Favorites has its own chip on Home, so it isn't counted here). */
internal val RecipeFilter.sheetCount: Int get() = count - (if (favoritesOnly) 1 else 0)

@Composable
internal fun homeChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
    iconColor = LocalAccent.current,
)

/**
 * The one row under the search bar: Filter button, All recipes, Favorites, each collection
 * and a fixed + for a new collection. Tags live in the Filter sheet, so the row stays short
 * however many tags there are. Rename or delete a collection: open it and tap ⋮, or long-press it.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CollectionRow(
    filter: RecipeFilter,
    collections: List<RecipeCollection>,
    onFilter: () -> Unit,
    onFavorites: () -> Unit,
    onCollection: (Long?) -> Unit,
    onNewCollection: () -> Unit,
    onRename: (RecipeCollection) -> Unit,
    onDelete: (RecipeCollection) -> Unit,
) {
    val rowState = androidx.compose.foundation.lazy.rememberLazyListState()
    // A collection opened from elsewhere (just made, say) scrolls into view.
    LaunchedEffect(filter.collectionId, collections.size) {
        val index = collections.indexOfFirst { it.id == filter.collectionId }
        if (index >= 0 && rowState.layoutInfo.visibleItemsInfo.none { it.index == index + 3 }) rowState.animateScrollToItem(index + 3)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
    LazyRow(
        state = rowState,
        // A soft fade at the right edge shows that more chips are hidden there.
        modifier = Modifier.weight(1f).fadeEnd(rowState.canScrollForward),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "filter") {
            val n = filter.sheetCount
            FilterChip(
                selected = n > 0,
                onClick = onFilter,
                label = { Text(if (n > 0) "${stringResource(Res.string.filter_button)} ($n)" else stringResource(Res.string.filter_button)) },
                leadingIcon = { Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                colors = homeChipColors(),
                modifier = Modifier.height(40.dp),
            )
        }
        item(key = "all") {
            FilterChip(
                selected = filter.collectionId == null && !filter.favoritesOnly,
                onClick = {
                    onCollection(null)
                    if (filter.favoritesOnly) onFavorites()
                },
                label = { Text(stringResource(Res.string.collections_all)) },
                colors = homeChipColors(),
                modifier = Modifier.height(40.dp),
            )
        }
        item(key = "favorites") {
            // Just the heart until it's chosen, so your collections come into view sooner.
            val chosen = filter.favoritesOnly
            val name = stringResource(Res.string.filter_favorites)
            val heart = @Composable {
                Icon(
                    Icons.Filled.Favorite,
                    contentDescription = if (chosen) null else name,
                    tint = if (chosen) MaterialTheme.colorScheme.onPrimary else LocalAccent.current,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
            FilterChip(
                selected = chosen,
                onClick = onFavorites,
                label = { if (chosen) Text(name) else heart() },
                leadingIcon = if (chosen) heart else null,
                colors = homeChipColors(),
                modifier = Modifier.height(40.dp),
            )
        }
        items(collections, key = { "c${it.id}" }) { c ->
            var menu by remember { mutableStateOf(false) }
            Box {
                val selected = filter.collectionId == c.id
                // FilterChip has no long-press, so this is a chip-shaped Surface via combinedClickable.
                androidx.compose.material3.Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    border = if (selected) null else androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .height(40.dp)
                        .clip(MaterialTheme.shapes.small)
                        .combinedClickable(
                            onClick = { onCollection(if (selected) null else c.id) },
                            onLongClick = { menu = true },
                        ),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 12.dp)) {
                        Icon(
                            Icons.Filled.Folder,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else LocalAccent.current,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("${c.name} · ${c.recipeCount}", style = MaterialTheme.typography.labelLarge)
                    }
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(stringResource(Res.string.rename)) }, onClick = { menu = false; onRename(c) })
                    DropdownMenuItem(text = { Text(stringResource(Res.string.collection_delete)) }, onClick = { menu = false; onDelete(c) })
                }
            }
        }
    }
        IconButton(onClick = onNewCollection, modifier = Modifier.padding(end = 8.dp)) {
            Icon(Icons.Filled.Add, contentDescription = stringResource(Res.string.collection_new), tint = LocalAccent.current)
        }
    }
}

/** Under the chips while a collection is open: put recipes in it, or rename or delete it behind ⋮. */
@Composable
internal fun OpenCollectionRow(collection: RecipeCollection, onPick: () -> Unit, onRename: () -> Unit, onDelete: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        TextButton(onClick = onPick, modifier = Modifier.weight(1f, fill = false)) {
            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                stringResource(Res.string.collection_pick, collection.name),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Spacer(Modifier.weight(0.01f))
        Box {
            var menu by remember { mutableStateOf(false) }
            IconButton(onClick = { menu = true }) {
                Icon(Icons.Filled.MoreVert, contentDescription = stringResource(Res.string.more_options))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.rename)) },
                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                    onClick = { menu = false; onRename() },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.collection_delete)) },
                    leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                    onClick = { menu = false; onDelete() },
                )
            }
        }
    }
}

/** The chosen sheet filters as small chips with an x, plus "Clear filters". */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ActiveFilters(
    filter: RecipeFilter,
    tags: List<Tag>,
    onVegetarian: () -> Unit,
    onRating: (Int) -> Unit,
    onDifficulty: (Int) -> Unit,
    onTime: (Int) -> Unit,
    onTag: (Long) -> Unit,
    onClear: () -> Unit,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        @Composable
        fun Active(label: String, onRemove: () -> Unit) {
            InputChip(
                selected = true,
                onClick = onRemove,
                label = { Text(label) },
                trailingIcon = { Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(InputChipDefaults.IconSize)) },
                colors = InputChipDefaults.inputChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedTrailingIconColor = MaterialTheme.colorScheme.onPrimary,
                ),
            )
        }
        if (filter.vegetarianOnly) Active(stringResource(Res.string.vegetarian), onVegetarian)
        if (filter.minRating > 0) Active(ratingLabel(filter.minRating)) { onRating(filter.minRating) }
        if (filter.maxTime != 0) Active(timeLabel(filter.maxTime)) { onTime(filter.maxTime) }
        filter.difficulties.sorted().forEach { d -> difficultyLabel(d)?.let { Active(stringResource(it)) { onDifficulty(d) } } }
        tags.filter { it.id in filter.tagIds }.forEach { t -> Active(t.name) { onTag(t.id) } }
        TextButton(onClick = onClear, modifier = Modifier.height(40.dp)) {
            Text(stringResource(Res.string.clear_filters))
        }
    }
}

@Composable
private fun timeLabel(t: Int): String = when (t) {
    15 -> stringResource(Res.string.filter_time_15)
    30 -> stringResource(Res.string.filter_time_30)
    60 -> stringResource(Res.string.filter_time_60)
    else -> stringResource(Res.string.filter_time_long)
}

@Composable
private fun ratingLabel(stars: Int): String =
    if (stars >= 5) "★★★★★" else stringResource(Res.string.filter_rating_min, stars)

/** Everything to narrow the list down: vegetarian, rating, difficulty, tags (searchable) and sort. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun FilterSheet(
    filter: RecipeFilter,
    tags: List<Tag>,
    sort: RecipeSort,
    resultCount: Int?,
    onVegetarian: () -> Unit,
    onRating: (Int) -> Unit,
    onDifficulty: (Int) -> Unit,
    onTime: (Int) -> Unit,
    onTag: (Long) -> Unit,
    onSort: (RecipeSort) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.filter_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                if (filter.sheetCount > 0) TextButton(onClick = onClear) { Text(stringResource(Res.string.clear_filters)) }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                FilterChip(
                    selected = filter.vegetarianOnly,
                    onClick = onVegetarian,
                    label = { Text(stringResource(Res.string.vegetarian)) },
                    leadingIcon = { Icon(Icons.Filled.Eco, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                    colors = homeChipColors(),
                    modifier = Modifier.height(40.dp),
                )
            }

            SectionTitle(stringResource(Res.string.filter_rating))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3, 4, 5).forEach { n ->
                    FilterChip(
                        selected = filter.minRating == n,
                        onClick = { onRating(n) },
                        label = { Text(ratingLabel(n)) },
                        leadingIcon = if (n < 5) {
                            { Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                        } else null,
                        colors = homeChipColors(),
                        modifier = Modifier.height(40.dp),
                    )
                }
            }

            SectionTitle(stringResource(Res.string.filter_time))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 60, -1).forEach { t ->
                    FilterChip(
                        selected = filter.maxTime == t,
                        onClick = { onTime(t) },
                        label = { Text(timeLabel(t)) },
                        leadingIcon = { Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                        colors = homeChipColors(),
                        modifier = Modifier.height(40.dp),
                    )
                }
            }

            SectionTitle(stringResource(Res.string.difficulty_title))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1, 2, 3).forEach { d ->
                    FilterChip(
                        selected = d in filter.difficulties,
                        onClick = { onDifficulty(d) },
                        label = { Text(stringResource(difficultyLabel(d)!!)) },
                        colors = homeChipColors(),
                        modifier = Modifier.height(40.dp),
                    )
                }
            }

            if (tags.isNotEmpty()) {
                SectionTitle(stringResource(Res.string.filter_tags))
                var find by remember { mutableStateOf("") }
                if (tags.size > 8) {
                    OutlinedTextField(
                        value = find,
                        onValueChange = { find = it },
                        singleLine = true,
                        placeholder = { Text(stringResource(Res.string.filter_tags_search)) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                }
                // Selected tags first, so they're never hidden by the search.
                val shown = tags
                    .filter { it.id in filter.tagIds || find.isBlank() || it.name.contains(find.trim(), ignoreCase = true) }
                    .sortedByDescending { it.id in filter.tagIds }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shown.forEach { tag ->
                        val on = tag.id in filter.tagIds
                        FilterChip(
                            selected = on,
                            onClick = { onTag(tag.id) },
                            label = { Text(tag.name) },
                            // The tick slides in as the chip fills with colour.
                            leadingIcon = { ChipTick(on) },
                            colors = homeChipColors(),
                            modifier = Modifier.height(40.dp),
                        )
                    }
                }
            }

            SectionTitle(stringResource(Res.string.menu_sort))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    RecipeSort.FAVORITES_FIRST to Res.string.sort_favorites_first,
                    RecipeSort.NEWEST_FIRST to Res.string.sort_newest_first,
                    RecipeSort.A_TO_Z to Res.string.sort_a_to_z,
                    RecipeSort.BEST_RATED to Res.string.sort_best_rated,
                    RecipeSort.QUICKEST to Res.string.sort_quickest,
                ).forEach { (option, label) ->
                    FilterChip(
                        selected = sort == option,
                        onClick = { onSort(option) },
                        label = { Text(stringResource(label)) },
                        colors = homeChipColors(),
                        modifier = Modifier.height(40.dp),
                    )
                }
            }

            Button(
                onClick = onDismiss,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 12.dp).height(56.dp),
            ) {
                Text(stringResource(Res.string.filter_show, resultCount ?: 0))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
    )
}

/** "Continue with …": the recipe opened last, one tap away. */
@Composable
internal fun ContinueCard(recipe: RecipeSummary, onOpen: () -> Unit, onClose: () -> Unit) {
    Card(
        onClick = onOpen,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RecipeImage(photoPath = recipe.photoPath, contentDescription = null, modifier = Modifier.size(56.dp))
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(Res.string.continue_with), style = MaterialTheme.typography.labelMedium)
                }
                Text(recipe.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            // Not interested: hide it until another recipe is opened.
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.continue_close))
            }
        }
    }
}

/** Name a new collection, or rename one ([initial] set). */
@Composable
internal fun CollectionNameDialog(initial: String?, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (initial == null) Res.string.collection_new else Res.string.rename)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                placeholder = { Text(stringResource(Res.string.collection_name_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) {
                Text(stringResource(if (initial == null) Res.string.collection_create else Res.string.save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
internal fun DeleteCollectionDialog(name: String, onDelete: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.collection_delete)) },
        text = { Text(stringResource(Res.string.collection_delete_body, name)) },
        confirmButton = { TextButton(onClick = onDelete) { Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/**
 * While typing in search, tags that match show as chips: one tap filters on that tag
 * and clears the search text (handy once there are too many tags to scroll through).
 */
@Composable
internal fun TagSuggestions(query: String, tags: List<Tag>, selected: Set<Long>, onPick: (Long) -> Unit) {
    val q = query.trim()
    val matches = if (q.isEmpty()) emptyList() else
        tags.filter { it.id !in selected && it.name.contains(q, ignoreCase = true) }
            .sortedByDescending { it.name.startsWith(q, ignoreCase = true) }
            .take(10)
    androidx.compose.animation.AnimatedVisibility(matches.isNotEmpty()) {
        LazyRow(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(matches, key = { "s${it.id}" }) { tag ->
                FilterChip(
                    selected = false,
                    onClick = { onPick(tag.id) },
                    label = { Text(tag.name) },
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) },
                    colors = homeChipColors(),
                    modifier = Modifier.height(40.dp),
                )
            }
        }
    }
}

/** "Unsaved recipe": Android closed the app while you were adding or editing one. */
@Composable
internal fun DraftCard(draft: io.github.stableboy1.cookbook.data.EditDraft, onContinue: () -> Unit, onDiscard: () -> Unit) {
    androidx.compose.material3.Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.draft_title), style = MaterialTheme.typography.labelMedium)
                Text(
                    draft.title.ifBlank { stringResource(Res.string.draft_untitled) },
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onDiscard) { Text(stringResource(Res.string.discard)) }
            TextButton(onClick = onContinue) { Text(stringResource(Res.string.draft_continue)) }
        }
    }
}


/** A tick that slides into a selected chip (and out again). */
@Composable
internal fun ChipTick(visible: Boolean) {
    // Without the tick, a small gap keeps the label where a chip without an icon has it.
    val width by androidx.compose.animation.core.animateDpAsState(if (visible) FilterChipDefaults.IconSize else 8.dp)
    androidx.compose.foundation.layout.Box(Modifier.width(width).clipToBounds()) {
        androidx.compose.animation.AnimatedVisibility(
            visible = visible,
            enter = androidx.compose.animation.scaleIn() + androidx.compose.animation.fadeIn(),
            exit = androidx.compose.animation.scaleOut() + androidx.compose.animation.fadeOut(),
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize))
        }
    }
}


/** Fades the last 32 dp out, to hint that a row scrolls further. */
private fun Modifier.fadeEnd(show: Boolean): Modifier = if (!show) this else this
    .graphicsLayer { compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val width = 32.dp.toPx()
        drawRect(
            brush = androidx.compose.ui.graphics.Brush.horizontalGradient(
                colors = listOf(androidx.compose.ui.graphics.Color.Black, androidx.compose.ui.graphics.Color.Transparent),
                startX = size.width - width,
                endX = size.width,
            ),
            topLeft = androidx.compose.ui.geometry.Offset(size.width - width, 0f),
            size = androidx.compose.ui.geometry.Size(width, size.height),
            blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
        )
    }
