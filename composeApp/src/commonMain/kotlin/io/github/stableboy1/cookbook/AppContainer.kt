package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.AppDatabase
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.platform.PhotoStorage

/** Manual dependency wiring: one database and repository for the whole app. */
class AppContainer(database: AppDatabase, photoStorage: PhotoStorage) {
    val repository = RecipeRepository(database.recipeDao(), photoStorage)
    val backup = BackupService(repository)
}
