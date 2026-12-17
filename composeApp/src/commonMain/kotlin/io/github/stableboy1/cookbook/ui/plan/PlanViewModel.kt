package io.github.stableboy1.cookbook.ui.plan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.PlannedMeal
import io.github.stableboy1.cookbook.data.RecipeFilter
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.data.RecipeSort
import io.github.stableboy1.cookbook.data.RecipeSummary
import io.github.stableboy1.cookbook.platform.todayEpochDay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The simple calendar: one week at a time, with the recipes planned on each day. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlanViewModel(private val repository: RecipeRepository) : ViewModel() {

    /** Monday of the week shown. */
    var weekStart by mutableStateOf(Days.weekStart(todayEpochDay()))
        private set

    val planned: StateFlow<List<PlannedMeal>?> = snapshotFlow { weekStart }
        .flatMapLatest { start -> repository.observePlanned(start, start + 6) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    var pickerQuery by mutableStateOf("")

    /** Recipes for the "Add a recipe" picker, A to Z, filtered by [pickerQuery]. */
    val pickerRecipes: StateFlow<List<RecipeSummary>> = snapshotFlow { pickerQuery }
        .flatMapLatest { q -> repository.observeRecipes(RecipeFilter(query = q), RecipeSort.A_TO_Z) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun previousWeek() {
        weekStart -= 7
    }

    fun nextWeek() {
        weekStart += 7
    }

    fun thisWeek() {
        weekStart = Days.weekStart(todayEpochDay())
    }

    fun add(day: Int, recipeId: Long) {
        viewModelScope.launch { repository.plan(recipeId, day) }
    }

    fun remove(mealId: Long) {
        viewModelScope.launch { repository.unplan(mealId) }
    }
}
