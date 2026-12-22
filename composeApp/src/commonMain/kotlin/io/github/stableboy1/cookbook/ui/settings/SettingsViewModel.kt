package io.github.stableboy1.cookbook.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.AppLanguage
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.data.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: RecipeRepository) : ViewModel() {
    val themeMode: StateFlow<ThemeMode?> =
        repository.observeThemeMode().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val keepScreenOn: StateFlow<Boolean?> =
        repository.observeKeepScreenOn().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val language: StateFlow<AppLanguage?> =
        repository.observeLanguage().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val recipeCount: StateFlow<Int?> =
        repository.observeRecipeCount().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val lastBackup: StateFlow<Long?> =
        repository.observeLastBackup().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    val timerSound: StateFlow<Boolean?> =
        repository.observeTimerSound().stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val timerVibrate: StateFlow<Boolean?> =
        repository.observeTimerVibrate().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val shoppingMetric: StateFlow<Boolean?> =
        repository.observeShoppingMetric().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val recipeTextSize: StateFlow<String?> =
        repository.observeRecipeTextSize().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun setRecipeTextSize(size: String) {
        viewModelScope.launch { repository.setRecipeTextSize(size) }
    }

    fun setShoppingMetric(on: Boolean) {
        viewModelScope.launch { repository.setShoppingMetric(on) }
    }

    fun setTimerSound(on: Boolean) {
        viewModelScope.launch { repository.setTimerSound(on) }
    }

    fun setTimerVibrate(on: Boolean) {
        viewModelScope.launch { repository.setTimerVibrate(on) }
    }

    fun setKeepScreenOn(on: Boolean) {
        viewModelScope.launch { repository.setKeepScreenOn(on) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { repository.setLanguage(language) }
    }
}
