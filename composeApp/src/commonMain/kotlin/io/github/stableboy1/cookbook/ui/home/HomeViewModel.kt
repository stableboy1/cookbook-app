package io.github.stableboy1.cookbook.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.RecipeCollection
import io.github.stableboy1.cookbook.data.EditDraft
import io.github.stableboy1.cookbook.data.RecipeFilter
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.data.RecipeSort
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.data.Tag
import io.github.stableboy1.cookbook.data.ViewMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class HomeViewModel(private val repository: RecipeRepository) : ViewModel() {

    /** Search text, chips and sheet filters, and the chosen collection. */
    var filter by mutableStateOf(RecipeFilter())
        private set

    val query: String get() = filter.query
    val favoritesOnly: Boolean get() = filter.favoritesOnly
    val selectedTags: Set<Long> get() = filter.tagIds

    /** Any filter on apart from the search text and the collection (shows "Clear filters"). */
    val hasChipFilter: Boolean get() = filter.count > 0

    val sort: StateFlow<RecipeSort> =
        repository.observeSort().stateIn(viewModelScope, SharingStarted.Eagerly, RecipeSort.FAVORITES_FIRST)

    /** null while the first result is loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val recipes: StateFlow<List<RecipeSummary>?> =
        combine(snapshotFlow { filter }, repository.observeSort()) { f, sort -> f to sort }
            .flatMapLatest { (f, sort) -> repository.observeRecipes(f, sort) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val collections: StateFlow<List<RecipeCollection>> =
        repository.observeCollections().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Items on the shopping list still to buy (badge on Home). */
    val shoppingOpen: StateFlow<Int> = repository.observeShopping().map { list -> list.count { !it.checked } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** "Add recipes" to the selected collection: search text, and every recipe A to Z. */
    var pickerQuery by mutableStateOf("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val pickerRecipes: StateFlow<List<RecipeSummary>> = snapshotFlow { pickerQuery }
        .flatMapLatest { q -> repository.observeRecipes(RecipeFilter(query = q), RecipeSort.A_TO_Z) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The recipes in collection [id] now. */
    suspend fun collectionMembers(id: Long): Set<Long> =
        repository.observeRecipes(RecipeFilter(collectionId = id), RecipeSort.A_TO_Z).first().map { it.id }.toSet()

    fun setCollectionMembers(id: Long, before: Set<Long>, after: Set<Long>) {
        viewModelScope.launch {
            (after - before).forEach { repository.setInCollection(it, id, true) }
            (before - after).forEach { repository.setInCollection(it, id, false) }
        }
    }

    /** The recipe opened last, for "Continue with". */
    val lastOpened: StateFlow<RecipeSummary?> =
        repository.observeLastOpened().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun closeContinue() {
        viewModelScope.launch { repository.closeContinue() }
    }

    /** A recipe left unsaved when Android closed the app (Home offers to continue it). */
    val draft: StateFlow<EditDraft?> =
        repository.observeDraft().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun discardDraft() {
        viewModelScope.launch { repository.clearDraft() }
    }

    val tags: StateFlow<List<Tag>> =
        repository.observeUsedTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** null until the saved choice is read, so the screen doesn't flash the wrong layout. */
    val viewMode: StateFlow<ViewMode?> =
        repository.observeViewMode().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Recipes added since the last backup, when it's time to remind (else null). */
    val backupReminder: StateFlow<Int?> =
        repository.observeBackupReminder().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch { repository.ensureBackupMark() }
    }

    /** "Later": remind again after the next batch of new recipes. */
    fun snoozeBackupReminder() {
        viewModelScope.launch { repository.setBackupMark(repository.recipeCount()) }
    }

    private var shownFilter: Any? = null

    /**
     * True when [filter] (sort and chips) differs from what the list last showed. Remembered
     * here, not in the screen, so coming back from a recipe is not a change.
     */
    fun filterChanged(filter: Any): Boolean {
        val changed = shownFilter != null && shownFilter != filter
        shownFilter = filter
        return changed
    }

    fun onQueryChange(value: String) {
        filter = filter.copy(query = value)
    }

    fun toggleFavorites() {
        filter = filter.copy(favoritesOnly = !filter.favoritesOnly)
    }

    fun toggleTag(tagId: Long) {
        val tags = filter.tagIds
        filter = filter.copy(tagIds = if (tagId in tags) tags - tagId else tags + tagId)
    }

    fun toggleVegetarian() {
        filter = filter.copy(vegetarianOnly = !filter.vegetarianOnly)
    }

    /** 0 = any rating. */
    fun setMinRating(stars: Int) {
        filter = filter.copy(minRating = if (filter.minRating == stars) 0 else stars)
    }

    /** Tapping the chosen time again clears it. */
    fun setMaxTime(t: Int) {
        filter = filter.copy(maxTime = if (filter.maxTime == t) 0 else t)
    }

    fun toggleDifficulty(level: Int) {
        val d = filter.difficulties
        filter = filter.copy(difficulties = if (level in d) d - level else d + level)
    }

    /** null = all recipes. */
    fun selectCollection(id: Long?) {
        filter = filter.copy(collectionId = id)
    }

    /** "Clear filters": every chip and sheet filter off (the search text and collection stay). */
    fun clearChips() {
        filter = filter.copy(favoritesOnly = false, tagIds = emptySet(), vegetarianOnly = false, minRating = 0, difficulties = emptySet(), maxTime = 0)
    }

    /** Drops selected tags that no longer exist (e.g. deleted in Manage tags). */
    fun dropMissingTags(existing: List<Tag>) {
        val ids = existing.map { it.id }.toSet()
        if (!ids.containsAll(filter.tagIds)) filter = filter.copy(tagIds = filter.tagIds intersect ids)
    }

    fun dropMissingCollection(existing: List<RecipeCollection>) {
        val id = filter.collectionId ?: return
        if (existing.none { it.id == id }) filter = filter.copy(collectionId = null)
    }

    fun createCollection(name: String) {
        viewModelScope.launch { repository.createCollection(name)?.let { selectCollection(it) } }
    }

    fun renameCollection(id: Long, name: String) {
        viewModelScope.launch { repository.renameCollection(id, name) }
    }

    fun deleteCollection(id: Long) {
        if (filter.collectionId == id) selectCollection(null)
        viewModelScope.launch { repository.deleteCollection(id) }
    }

    /** A finger is on this recipe: read it already, so its page opens at once. */
    fun readAhead(id: Long) {
        viewModelScope.launch { repository.readAhead(id) }
    }

    fun toggleViewMode() {
        // 2 per row -> 3 per row -> list -> 2 per row.
        val next = when (viewMode.value) {
            ViewMode.GRID, null -> ViewMode.GRID3
            ViewMode.GRID3 -> ViewMode.LIST
            ViewMode.LIST -> ViewMode.GRID
        }
        viewModelScope.launch { repository.setViewMode(next) }
    }

    fun setSort(sort: RecipeSort) {
        viewModelScope.launch { repository.setSort(sort) }
    }
}
