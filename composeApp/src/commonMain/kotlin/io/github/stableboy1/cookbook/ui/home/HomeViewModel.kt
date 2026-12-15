package io.github.stableboy1.cookbook.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.data.Tag
import io.github.stableboy1.cookbook.data.ViewMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HomeFilter {
    data object None : HomeFilter
    data object Favorites : HomeFilter
    data class ByTag(val tagId: Long) : HomeFilter
}

class HomeViewModel(private val repository: RecipeRepository) : ViewModel() {

    var query by mutableStateOf("")
        private set

    var filter by mutableStateOf<HomeFilter>(HomeFilter.None)
        private set

    /** null while the first result is loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val recipes: StateFlow<List<RecipeSummary>?> =
        snapshotFlow { query to filter }
            .flatMapLatest { (q, f) ->
                repository.observeRecipes(
                    query = q,
                    favoritesOnly = f == HomeFilter.Favorites,
                    tagId = (f as? HomeFilter.ByTag)?.tagId,
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tags: StateFlow<List<Tag>> =
        repository.observeUsedTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** null until the saved choice is read, so the screen doesn't flash the wrong layout. */
    val viewMode: StateFlow<ViewMode?> =
        repository.observeViewMode().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun onQueryChange(value: String) {
        query = value
    }

    /** Tapping the selected chip again clears the filter. */
    fun onFilterTap(tapped: HomeFilter) {
        filter = if (filter == tapped) HomeFilter.None else tapped
    }

    fun clearFilter() {
        filter = HomeFilter.None
    }

    fun toggleViewMode() {
        val next = if (viewMode.value == ViewMode.LIST) ViewMode.GRID else ViewMode.LIST
        viewModelScope.launch { repository.setViewMode(next) }
    }
}
