package io.github.stableboy1.cookbook.ui.wheel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.RecipeFilter
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.data.RecipeSort
import io.github.stableboy1.cookbook.data.RecipeSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** What the wheel may land on. */
data class WheelChoices(
    val vegetarian: Boolean = false,
    val quick: Boolean = false,
    val topRated: Boolean = false,
    val favorites: Boolean = false,
)

/** "What shall I cook?": spin once, or several times for a week menu. */
@OptIn(ExperimentalCoroutinesApi::class)
class WheelViewModel(private val repository: RecipeRepository) : ViewModel() {

    var choices by mutableStateOf(WheelChoices())
        private set

    /** How many recipes to spin (1 = one recipe, more = a week menu). */
    var count by mutableStateOf(1)
        private set

    /** The recipes the wheel landed on, in order. */
    val results = mutableStateListOf<RecipeSummary>()

    var spinning by mutableStateOf(false)

    val candidates: StateFlow<List<RecipeSummary>?> = snapshotFlow { choices }
        .flatMapLatest { c ->
            repository.observeRecipes(
                RecipeFilter(favoritesOnly = c.favorites, vegetarianOnly = c.vegetarian, minRating = if (c.topRated) 4 else 0),
                RecipeSort.A_TO_Z,
            ).map { list -> if (c.quick) list.filter { (it.totalMinutes ?: Int.MAX_VALUE) <= 30 } else list }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun update(c: WheelChoices) {
        choices = c
    }

    fun chooseCount(n: Int) {
        count = n.coerceIn(1, 14)
    }

    /** A random recipe that isn't in the results yet (null when all are used). */
    fun pickNew(): RecipeSummary? {
        val taken = results.map { it.id }.toSet()
        return candidates.value.orEmpty().filter { it.id !in taken }.randomOrNull()
    }

    /** "Pick another" for one result: a random recipe not on the menu yet. */
    fun reroll(index: Int) {
        val next = pickNew() ?: return
        if (index in results.indices) results[index] = next
    }

    fun remove(index: Int) {
        if (index in results.indices) results.removeAt(index)
    }

    /** Puts the menu on the calendar from [firstDay] on, one recipe a day. */
    fun addToPlan(firstDay: Int, onDone: () -> Unit) {
        val ids = results.map { it.id }
        viewModelScope.launch {
            repository.planDays(ids, firstDay)
            onDone()
        }
    }
}
