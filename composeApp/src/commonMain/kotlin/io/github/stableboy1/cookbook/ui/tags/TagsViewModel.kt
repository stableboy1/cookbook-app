package io.github.stableboy1.cookbook.ui.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.data.TagUsage
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TagsViewModel(private val repository: RecipeRepository) : ViewModel() {

    /** null while loading. */
    val tags: StateFlow<List<TagUsage>?> =
        repository.observeTagUsage().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun rename(tagId: Long, newName: String) {
        viewModelScope.launch { repository.renameTag(tagId, newName) }
    }

    fun delete(tagId: Long) {
        viewModelScope.launch { repository.deleteTag(tagId) }
    }
}
