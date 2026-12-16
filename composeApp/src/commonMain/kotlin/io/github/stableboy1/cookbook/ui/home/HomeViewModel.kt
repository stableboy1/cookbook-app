package io.github.stableboy1.cookbook.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

class HomeViewModel(private val repository: RecipeRepository) : ViewModel() {

    var query by mutableStateOf("")
        private set

    var favoritesOnly by mutableStateOf(false)
        private set

    /** Selected tag chips. A recipe must have all of them. */
    var selectedTags by mutableStateOf<Set<Long>>(emptySet())
        private set

    val hasChipFilter: Boolean get() = favoritesOnly || selectedTags.isNotEmpty()

    val sort: StateFlow<RecipeSort> =
        repository.observeSort().stateIn(viewModelScope, SharingStarted.Eagerly, RecipeSort.FAVORITES_FIRST)

    /** null while the first result is loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val recipes: StateFlow<List<RecipeSummary>?> =
        combine(snapshotFlow { Triple(query, favoritesOnly, selectedTags) }, repository.observeSort()) { filter, sort ->
            filter to sort
        }
            .flatMapLatest { (filter, sort) ->
                val (q, favorites, tagIds) = filter
                repository.observeRecipes(query = q, favoritesOnly = favorites, tagIds = tagIds, sort = sort)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
        query = value
    }

    fun toggleFavorites() {
        favoritesOnly = !favoritesOnly
    }

    fun toggleTag(tagId: Long) {
        selectedTags = if (tagId in selectedTags) selectedTags - tagId else selectedTags + tagId
    }

    /** "Clear tags": every chip off, all recipes visible again. */
    fun clearChips() {
        favoritesOnly = false
        selectedTags = emptySet()
    }

    /** Drops selected tags that no longer exist (e.g. deleted in Manage tags). */
    fun dropMissingTags(existing: List<Tag>) {
        val ids = existing.map { it.id }.toSet()
        if (!ids.containsAll(selectedTags)) selectedTags = selectedTags intersect ids
    }

    fun toggleViewMode() {
        val next = if (viewMode.value == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
        viewModelScope.launch { repository.setViewMode(next) }
    }

    fun setSort(sort: RecipeSort) {
        viewModelScope.launch { repository.setSort(sort) }
    }
}
