package io.github.stableboy1.cookbook.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.data.RecipeCollection
import io.github.stableboy1.cookbook.data.RecipeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

sealed interface DetailState {
    data object Loading : DetailState
    data object Missing : DetailState
    data class Loaded(val recipe: Recipe) : DetailState
}

class DetailViewModel(
    val repository: RecipeRepository,
    val recipeId: Long,
) : ViewModel() {

    val state: StateFlow<DetailState> = repository.observeRecipe(recipeId)
        .map { recipe -> if (recipe == null) DetailState.Missing else DetailState.Loaded(recipe) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), repository.takeReadAhead(recipeId)?.let { DetailState.Loaded(it) } ?: DetailState.Loading)

    init {
        viewModelScope.launch {
            // Writing makes every list read again: not while the page is still opening.
            delay(OPENING)
            repository.markOpened(recipeId)
        }
    }

    /** All collections, for the "Add to collection" sheet. */
    val collections: StateFlow<List<RecipeCollection>> = repository.observeCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setInCollection(collectionId: Long, inIt: Boolean) {
        viewModelScope.launch { repository.setInCollection(recipeId, collectionId, inIt) }
    }

    fun addToNewCollection(name: String) {
        viewModelScope.launch { repository.addToCollections(recipeId, listOf(name)) }
    }

    /** The photo being framed after "Change photo", or null. */
    var adjustingPhoto by androidx.compose.runtime.mutableStateOf<String?>(null)

    fun onPhotoPicked(path: String) {
        adjustingPhoto = path
    }

    /** [croppedPath] is the framed copy, or null to keep the photo as picked. */
    fun onPhotoAdjusted(croppedPath: String?) {
        val picked = adjustingPhoto ?: return
        adjustingPhoto = null
        viewModelScope.launch {
            val use = croppedPath ?: picked
            repository.replacePhoto(recipeId, use)
            if (croppedPath != null && croppedPath != picked) repository.deletePhoto(picked)
        }
    }

    fun setVegetarian(on: Boolean) {
        viewModelScope.launch { repository.setVegetarian(recipeId, on) }
    }

    /** Times cooked to the end, shown when cooking mode finishes. */
    val timesCooked: StateFlow<Int> = repository.observeTimesCooked(recipeId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun markCooked() {
        viewModelScope.launch { repository.addTimeCooked(recipeId) }
    }

    fun setRating(rating: Int?) {
        viewModelScope.launch { repository.setRating(recipeId, rating) }
    }

    /** Plans this recipe on [day] (days since 1970-01-01). */
    fun plan(day: Int) {
        viewModelScope.launch { repository.plan(recipeId, day) }
    }

    fun addToShopping(scale: Double) {
        viewModelScope.launch { repository.addToShopping(recipeId, scale) }
    }

    fun toggleFavorite() {
        val recipe = (state.value as? DetailState.Loaded)?.recipe ?: return
        viewModelScope.launch { repository.setFavorite(recipe.id, !recipe.isFavorite) }
    }

    /** How many recipes use each tag, for the "delete everywhere" warning. */
    val tagUsage: StateFlow<Map<String, Int>> = repository.observeTagUsage()
        .map { list -> list.associate { it.name.lowercase() to it.recipeCount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun removeTag(name: String) {
        viewModelScope.launch { repository.removeTagFromRecipe(recipeId, name) }
    }

    fun undoRemoveTag(name: String) {
        viewModelScope.launch { repository.addTagToRecipe(recipeId, name) }
    }

    fun deleteTagEverywhere(name: String) {
        viewModelScope.launch { repository.deleteTagByName(name) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteRecipe(recipeId)
            onDeleted()
        }
    }
}

/** Longer than the page takes to open. */
private const val OPENING = 700L
