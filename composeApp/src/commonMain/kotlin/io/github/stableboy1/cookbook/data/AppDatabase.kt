package io.github.stableboy1.cookbook.data

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * Schema changes need a version bump plus a migration, so recipes survive app updates.
 * Exported schemas live in composeApp/schemas.
 */
@Database(
    entities = [
        RecipeEntity::class,
        IngredientEntity::class,
        StepEntity::class,
        TagEntity::class,
        RecipeTagCrossRef::class,
        SettingEntity::class,
        CollectionEntity::class,
        RecipeCollectionCrossRef::class,
        PlannedMealEntity::class,
        ShoppingItemEntity::class,
    ],
    version = 5,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // recipes.notes
        AutoMigration(from = 2, to = 3), // recipes.servings, recipes.totalMinutes
        AutoMigration(from = 3, to = 4), // vegetarian, rating, difficulty, last opened; collections; calendar
        AutoMigration(from = 4, to = 5), // shopping list
    ],
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
}

// The Room compiler generates the `actual` implementations.
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

const val DATABASE_NAME = "cookbook.db"

fun buildDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase =
    builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
