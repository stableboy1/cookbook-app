package io.github.stableboy1.cookbook.ui.shopping

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.RecipeFilter
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.data.RecipeSort
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.data.ShoppingItemEntity
import io.github.stableboy1.cookbook.data.Tag
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The shopping list, and the picker that adds whole recipes to it. */
@OptIn(ExperimentalCoroutinesApi::class)
class ShoppingViewModel(private val repository: RecipeRepository) : ViewModel() {

    val items: StateFlow<List<ShoppingItemEntity>?> =
        repository.observeShopping().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Picker: search text and tag chips. */
    var pickerFilter by mutableStateOf(RecipeFilter())

    val pickerRecipes: StateFlow<List<RecipeSummary>> = snapshotFlow { pickerFilter }
        .flatMapLatest { repository.observeRecipes(it, RecipeSort.A_TO_Z) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val tags: StateFlow<List<Tag>> =
        repository.observeUsedTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleTag(id: Long) {
        val t = pickerFilter.tagIds
        pickerFilter = pickerFilter.copy(tagIds = if (id in t) t - id else t + id)
    }

    fun addRecipes(ids: Collection<Long>) {
        viewModelScope.launch { ids.forEach { repository.addToShopping(it) } }
    }

    fun addText(text: String) {
        viewModelScope.launch { repository.addShoppingText(text) }
    }

    fun setChecked(ids: List<Long>, checked: Boolean) {
        viewModelScope.launch { repository.setShoppingChecked(ids, checked) }
    }

    /** Replaces a line (all its [ids]) with what was typed. */
    fun replace(ids: List<Long>, text: String) {
        val old = items.value.orEmpty().filter { it.id in ids }
        if (old.isEmpty() || text.isBlank()) return
        viewModelScope.launch { repository.replaceShopping(old, text) }
    }

    fun delete(ids: List<Long>) {
        viewModelScope.launch { repository.deleteShopping(ids) }
    }

    fun removeRecipe(recipeId: Long) {
        viewModelScope.launch { repository.removeRecipeFromShopping(recipeId) }
    }

    fun clearChecked() {
        viewModelScope.launch { repository.clearCheckedShopping() }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clearShopping() }
    }
}
