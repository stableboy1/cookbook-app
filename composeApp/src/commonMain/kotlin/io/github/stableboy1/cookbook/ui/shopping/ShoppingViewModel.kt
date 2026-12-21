package io.github.stableboy1.cookbook.ui.shopping

import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.MutableSharedFlow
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
import io.github.stableboy1.cookbook.data.Aisle
import io.github.stableboy1.cookbook.data.ShoppingAisles
import io.github.stableboy1.cookbook.data.ShoppingList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The shopping list, and the picker that adds whole recipes to it. */
@OptIn(ExperimentalCoroutinesApi::class, kotlin.time.ExperimentalTime::class)
class ShoppingViewModel(
    private val repository: RecipeRepository,
    private val social: io.github.stableboy1.cookbook.social.SocialService? = null,
) : ViewModel() {

    /** Your own aisle moves win over the shared ones, which win over the word list. */
    val aisleOf: StateFlow<(String) -> Aisle> =
        kotlinx.coroutines.flow.combine(repository.observeAisleMoves(), repository.observeSharedAisles()) { mine, shared ->
            val pick: (String) -> Aisle = { name ->
                val key = ShoppingList.nameKey(name)
                mine[key] ?: shared[key] ?: ShoppingAisles.of(name)
            }
            pick
        }.stateIn(viewModelScope, SharingStarted.Eagerly, ShoppingAisles::of)

    /** Puts an item in another aisle from now on (on this phone, and counts towards everyone's). */
    fun moveToAisle(name: String, aisle: Aisle) {
        viewModelScope.launch {
            repository.setAisleMove(ShoppingList.nameKey(name), aisle)
            val s = social ?: return@launch
            if (s.isSignedIn) runCatching { s.voteAisle(ShoppingList.nameKey(name), aisle.name) }
        }
    }

    init {
        // The aisles other Yummi users agreed on: downloaded at most once a day (a few KB).
        viewModelScope.launch {
            val s = social ?: return@launch
            val now = kotlin.time.Clock.System.now().toEpochMilliseconds()
            if (!s.isSignedIn || now - repository.sharedAislesAt() < 24 * 60 * 60 * 1000L) return@launch
            val shared = runCatching { s.sharedAisles() }.getOrNull() ?: return@launch
            repository.setSharedAisles(shared.mapNotNull { (k, v) -> runCatching { Aisle.valueOf(v) }.getOrNull()?.let { k to it } }.toMap(), now)
        }
    }


    val items: StateFlow<List<ShoppingItemEntity>?> =
        repository.observeShopping().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Picker: search text and tag chips. */
    var pickerFilter by mutableStateOf(RecipeFilter())

    val pickerRecipes: StateFlow<List<RecipeSummary>> = snapshotFlow { pickerFilter }
        .flatMapLatest { repository.observeRecipes(it, RecipeSort.A_TO_Z) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Photos of the recipes on the list, by recipe id. */
    val photos: StateFlow<Map<Long, String?>> = repository.observeRecipes(RecipeFilter(), RecipeSort.A_TO_Z)
        .map { all -> all.associate { it.id to it.photoPath } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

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

    private val _removed = MutableSharedFlow<List<ShoppingItemEntity>>(extraBufferCapacity = 1)

    /** Items that were just removed, to offer Undo. */
    val removed: SharedFlow<List<ShoppingItemEntity>> = _removed

    private fun remove(which: (ShoppingItemEntity) -> Boolean, delete: suspend () -> Unit) {
        val gone = items.value.orEmpty().filter(which)
        viewModelScope.launch {
            delete()
            if (gone.isNotEmpty()) _removed.emit(gone)
        }
    }

    fun restore(gone: List<ShoppingItemEntity>) {
        viewModelScope.launch { repository.restoreShopping(gone) }
    }

    fun delete(ids: List<Long>) = remove({ it.id in ids }) { repository.deleteShopping(ids) }

    fun removeRecipe(recipeId: Long) = remove({ it.recipeId == recipeId }) { repository.removeRecipeFromShopping(recipeId) }

    fun clearChecked() = remove({ it.checked }) { repository.clearCheckedShopping() }

    fun clearAll() = remove({ true }) { repository.clearShopping() }
}
