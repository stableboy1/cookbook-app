package io.github.stableboy1.cookbook.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecipeDao {

    /**
     * [pattern] is a ready-made LIKE pattern ("%soup%") or empty for no text filter.
     * [tagId] 0 means no tag filter.
     */
    @Transaction
    @Query(
        """
        SELECT * FROM recipes
        WHERE (:pattern = ''
               OR title LIKE :pattern ESCAPE '\'
               OR id IN (SELECT recipeId FROM ingredients WHERE name LIKE :pattern ESCAPE '\'))
          AND (:favoritesOnly = 0 OR isFavorite = 1)
          AND (:tagId = 0 OR id IN (SELECT recipeId FROM recipe_tags WHERE tagId = :tagId))
        ORDER BY title COLLATE NOCASE
        """,
    )
    abstract fun observeRecipes(pattern: String, favoritesOnly: Boolean, tagId: Long): Flow<List<RecipeWithTags>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    abstract fun observeRecipe(id: Long): Flow<RecipeFull?>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    abstract suspend fun getRecipe(id: Long): RecipeFull?

    @Query("SELECT * FROM recipes WHERE id = :id")
    abstract suspend fun getRecipeRow(id: Long): RecipeEntity?

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY title COLLATE NOCASE")
    abstract suspend fun getAllRecipes(): List<RecipeFull>

    @Query("SELECT title FROM recipes")
    abstract suspend fun getAllTitles(): List<String>

    @Query("SELECT * FROM tags WHERE id IN (SELECT tagId FROM recipe_tags) ORDER BY name COLLATE NOCASE")
    abstract fun observeUsedTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE")
    abstract fun observeAllTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags WHERE name = :name COLLATE NOCASE LIMIT 1")
    abstract suspend fun findTag(name: String): TagEntity?

    @Insert
    abstract suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Update
    abstract suspend fun updateRecipe(recipe: RecipeEntity)

    @Query("UPDATE recipes SET isFavorite = :favorite WHERE id = :id")
    abstract suspend fun setFavorite(id: Long, favorite: Boolean)

    @Insert
    abstract suspend fun insertIngredients(items: List<IngredientEntity>)

    @Insert
    abstract suspend fun insertSteps(items: List<StepEntity>)

    @Insert
    abstract suspend fun insertTag(tag: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertTagRefs(refs: List<RecipeTagCrossRef>)

    @Query("DELETE FROM ingredients WHERE recipeId = :recipeId")
    abstract suspend fun deleteIngredients(recipeId: Long)

    @Query("DELETE FROM steps WHERE recipeId = :recipeId")
    abstract suspend fun deleteSteps(recipeId: Long)

    @Query("DELETE FROM recipe_tags WHERE recipeId = :recipeId")
    abstract suspend fun deleteTagRefs(recipeId: Long)

    @Query("DELETE FROM recipes WHERE id = :id")
    abstract suspend fun deleteRecipeRow(id: Long)

    /** Inserts or updates a recipe with all its children in one transaction. Returns the recipe id. */
    @Transaction
    open suspend fun saveRecipe(
        recipe: RecipeEntity,
        ingredients: List<IngredientEntity>,
        steps: List<StepEntity>,
        tagNames: List<String>,
    ): Long {
        val existing = if (recipe.id != 0L) getRecipeRow(recipe.id) else null
        val id = if (existing == null) {
            insertRecipe(recipe.copy(id = 0))
        } else {
            // Keep the original creation time; favorite is changed from the detail screen only.
            updateRecipe(recipe.copy(createdAt = existing.createdAt, isFavorite = existing.isFavorite))
            existing.id
        }
        deleteIngredients(id)
        deleteSteps(id)
        deleteTagRefs(id)
        insertIngredients(ingredients.mapIndexed { index, item -> item.copy(id = 0, recipeId = id, position = index) })
        insertSteps(steps.mapIndexed { index, item -> item.copy(id = 0, recipeId = id, position = index) })
        val refs = tagNames.map { name ->
            val tagId = findTag(name)?.id ?: insertTag(TagEntity(name = name))
            RecipeTagCrossRef(recipeId = id, tagId = tagId)
        }.distinct()
        insertTagRefs(refs)
        return id
    }

    @Transaction
    open suspend fun deleteRecipe(id: Long) {
        deleteIngredients(id)
        deleteSteps(id)
        deleteTagRefs(id)
        deleteRecipeRow(id)
    }

    @Query("SELECT settingValue FROM settings WHERE settingKey = :key")
    abstract fun observeSetting(key: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putSetting(setting: SettingEntity)
}
