package io.github.stableboy1.cookbook.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.data.RecipeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DetailState {
    data object Loading : DetailState
    data object Missing : DetailState
    data class Loaded(val recipe: Recipe) : DetailState
}

class DetailViewModel(
    private val repository: RecipeRepository,
    private val recipeId: Long,
) : ViewModel() {

    val state: StateFlow<DetailState> = repository.observeRecipe(recipeId)
        .map { recipe -> if (recipe == null) DetailState.Missing else DetailState.Loaded(recipe) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailState.Loading)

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
