package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.AppDatabase
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.platform.PhotoStorage
import io.github.stableboy1.cookbook.social.SocialService

/** Manual dependency wiring: one database and repository for the whole app. */
class AppContainer(database: AppDatabase, val photoStorage: PhotoStorage) {
    val repository = RecipeRepository(database.recipeDao(), photoStorage)
    val backup = BackupService(repository)

    /** Accounts and friends (online). Created on first use, so the cookbook never waits for it. */
    val social by lazy { SocialService() }
}
