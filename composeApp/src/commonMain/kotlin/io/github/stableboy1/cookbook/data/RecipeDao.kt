package io.github.stableboy1.cookbook.data

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecipeDao {

    /**
     * [pattern] is a ready-made LIKE pattern ("%soup%") or empty for no text filter.
     * A recipe must have every tag in [tagIds] ([tagCount] = its size; 0 means no tag filter).
     * [sort]: 0 = favorites first, 1 = newest first, 2 = A to Z (see [RecipeSort]).
     */
    @Transaction
    @Query(
        """
        SELECT * FROM recipes
        WHERE (:pattern = ''
               OR title LIKE :pattern ESCAPE '\'
               OR id IN (SELECT recipeId FROM ingredients WHERE name LIKE :pattern ESCAPE '\'))
          AND (:favoritesOnly = 0 OR isFavorite = 1)
          AND (:tagCount = 0 OR id IN (
                SELECT recipeId FROM recipe_tags WHERE tagId IN (:tagIds)
                GROUP BY recipeId HAVING COUNT(DISTINCT tagId) = :tagCount))
        ORDER BY
          CASE WHEN :sort = 0 THEN isFavorite ELSE 0 END DESC,
          CASE WHEN :sort = 1 THEN createdAt ELSE 0 END DESC,
          title COLLATE NOCASE
        """,
    )
    abstract fun observeRecipes(
        pattern: String,
        favoritesOnly: Boolean,
        tagIds: List<Long>,
        tagCount: Int,
        sort: Int,
    ): Flow<List<RecipeWithTags>>

    /** Title, extra info, ingredient names, steps and tags of every recipe, for searching in Kotlin. */
    @Query(
        """
        SELECT r.id AS id,
          r.title || ' ' || r.notes
          || ' ' || COALESCE((SELECT group_concat(i.name, ' ') FROM ingredients i WHERE i.recipeId = r.id), '')
          || ' ' || COALESCE((SELECT group_concat(s.text, ' ') FROM steps s WHERE s.recipeId = r.id), '')
          || ' ' || COALESCE((SELECT group_concat(t.name, ' ') FROM tags t
                              JOIN recipe_tags rt ON rt.tagId = t.id WHERE rt.recipeId = r.id), '') AS text
        FROM recipes r
        """,
    )
    abstract fun observeSearchText(): Flow<List<SearchText>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    abstract fun observeRecipe(id: Long): Flow<RecipeFull?>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    abstract suspend fun getRecipe(id: Long): RecipeFull?

    @Query("SELECT * FROM recipes WHERE id = :id")
    abstract suspend fun getRecipeRow(id: Long): RecipeEntity?

    @Query("SELECT id, photoPath FROM recipes WHERE photoPath IS NOT NULL")
    abstract suspend fun getPhotoPaths(): List<RecipePhoto>

    /** Changes only the stored photo, not updatedAt (the recipe itself didn't change). */
    @Query("UPDATE recipes SET photoPath = :photoPath WHERE id = :id")
    abstract suspend fun setPhotoPath(id: Long, photoPath: String?)

    @Transaction
    @Query("SELECT * FROM recipes ORDER BY title COLLATE NOCASE")
    abstract suspend fun getAllRecipes(): List<RecipeFull>

    @Query("SELECT COALESCE(MAX(updatedAt), 0) FROM recipes")
    abstract fun observeLastUpdate(): Flow<Long>

    @Query("SELECT COUNT(*) FROM recipes")
    abstract fun observeRecipeCount(): Flow<Int>

    @Query("SELECT title FROM recipes")
    abstract suspend fun getAllTitles(): List<String>

    @Query("SELECT * FROM tags WHERE id IN (SELECT tagId FROM recipe_tags) ORDER BY name COLLATE NOCASE")
    abstract fun observeUsedTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY name COLLATE NOCASE")
    abstract fun observeAllTags(): Flow<List<TagEntity>>

    /** All tags with how many recipes use each one (for Manage tags). */
    @Query(
        """
        SELECT tags.id AS id, tags.name AS name, COUNT(recipe_tags.recipeId) AS recipeCount
        FROM tags LEFT JOIN recipe_tags ON recipe_tags.tagId = tags.id
        GROUP BY tags.id ORDER BY tags.name COLLATE NOCASE
        """,
    )
    abstract fun observeTagUsage(): Flow<List<TagUsage>>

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

    @Query("DELETE FROM recipe_tags WHERE recipeId = :recipeId AND tagId = :tagId")
    abstract suspend fun deleteTagRef(recipeId: Long, tagId: Long)

    @Query("DELETE FROM recipe_tags WHERE tagId = :tagId")
    abstract suspend fun deleteRefsOfTag(tagId: Long)

    @Query("DELETE FROM tags WHERE id = :tagId")
    abstract suspend fun deleteTagRow(tagId: Long)

    @Query("UPDATE tags SET name = :name WHERE id = :tagId")
    abstract suspend fun renameTagRow(tagId: Long, name: String)

    @Query("UPDATE OR IGNORE recipe_tags SET tagId = :toTagId WHERE tagId = :fromTagId")
    abstract suspend fun moveTagRefs(fromTagId: Long, toTagId: Long)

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
            // Keep the original creation time; favorite and rating are changed on the recipe page only.
            updateRecipe(
                recipe.copy(
                    createdAt = existing.createdAt,
                    isFavorite = existing.isFavorite,
                    myRating = existing.myRating,
                    lastOpenedAt = existing.lastOpenedAt,
                ),
            )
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
        deleteCollectionRefsOfRecipe(id)
        deletePlannedOfRecipe(id)
        deleteIngredients(id)
        deleteSteps(id)
        deleteTagRefs(id)
        deleteRecipeRow(id)
    }

    /** Removes a tag from every recipe and forgets it. */
    @Transaction
    open suspend fun deleteTag(tagId: Long) {
        deleteRefsOfTag(tagId)
        deleteTagRow(tagId)
    }

    /**
     * Renames a tag. If another tag already has that name (ignoring case), the two are merged:
     * recipes with this tag get the other one instead.
     */
    @Transaction
    open suspend fun renameTag(tagId: Long, newName: String) {
        val other = findTag(newName)
        if (other == null || other.id == tagId) {
            renameTagRow(tagId, newName)
        } else {
            moveTagRefs(tagId, other.id)
            deleteTag(tagId) // refs left here were duplicates (recipe already had the other tag)
        }
    }

    @Transaction
    open suspend fun addTagToRecipe(recipeId: Long, name: String) {
        val tagId = findTag(name)?.id ?: insertTag(TagEntity(name = name))
        insertTagRefs(listOf(RecipeTagCrossRef(recipeId, tagId)))
    }

    @Query("SELECT settingValue FROM settings WHERE settingKey = :key")
    abstract fun observeSetting(key: String): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun putSetting(setting: SettingEntity)

    // ---- Rating, last opened ----

    @Query("UPDATE recipes SET myRating = :rating WHERE id = :id")
    abstract suspend fun setRating(id: Long, rating: Int?)

    @Query("UPDATE recipes SET vegetarian = :on WHERE id = :id")
    abstract suspend fun setVegetarian(id: Long, on: Boolean)

    @Query("UPDATE recipes SET lastOpenedAt = :millis WHERE id = :id")
    abstract suspend fun setLastOpened(id: Long, millis: Long)

    @Query("SELECT * FROM recipes WHERE lastOpenedAt IS NOT NULL ORDER BY lastOpenedAt DESC LIMIT 1")
    abstract fun observeLastOpened(): Flow<RecipeEntity?>

    // ---- Collections ----

    @Query(
        """
        SELECT c.id AS id, c.name AS name, COUNT(rc.recipeId) AS recipeCount
        FROM collections c LEFT JOIN recipe_collections rc ON rc.collectionId = c.id
        GROUP BY c.id ORDER BY c.name COLLATE NOCASE
        """,
    )
    abstract fun observeCollections(): Flow<List<CollectionUsage>>

    @Query("SELECT recipeId, collectionId FROM recipe_collections")
    abstract fun observeCollectionRefs(): Flow<List<RecipeCollectionRow>>

    @Query("SELECT * FROM collections WHERE name = :name COLLATE NOCASE LIMIT 1")
    abstract suspend fun findCollection(name: String): CollectionEntity?

    @Insert
    abstract suspend fun insertCollection(collection: CollectionEntity): Long

    @Query("UPDATE collections SET name = :name WHERE id = :id")
    abstract suspend fun renameCollection(id: Long, name: String)

    @Query("DELETE FROM recipe_collections WHERE collectionId = :id")
    abstract suspend fun deleteRefsOfCollection(id: Long)

    @Query("DELETE FROM collections WHERE id = :id")
    abstract suspend fun deleteCollectionRow(id: Long)

    @Transaction
    open suspend fun deleteCollection(id: Long) {
        deleteRefsOfCollection(id)
        deleteCollectionRow(id)
    }

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertCollectionRefs(refs: List<RecipeCollectionCrossRef>)

    @Query("DELETE FROM recipe_collections WHERE recipeId = :recipeId AND collectionId = :collectionId")
    abstract suspend fun deleteCollectionRef(recipeId: Long, collectionId: Long)

    @Query("DELETE FROM recipe_collections WHERE recipeId = :recipeId")
    abstract suspend fun deleteCollectionRefsOfRecipe(recipeId: Long)

    // ---- Calendar ----

    @Query(
        """
        SELECT p.id AS id, p.day AS day, p.recipeId AS recipeId, r.title AS title, r.photoPath AS photoPath,
               r.vegetarian AS vegetarian, r.totalMinutes AS totalMinutes
        FROM planned_meals p JOIN recipes r ON r.id = p.recipeId
        WHERE p.day BETWEEN :fromDay AND :toDay
        ORDER BY p.day, p.position, p.id
        """,
    )
    abstract fun observePlanned(fromDay: Int, toDay: Int): Flow<List<PlannedRow>>

    @Insert
    abstract suspend fun insertPlanned(meal: PlannedMealEntity): Long

    @Query("DELETE FROM planned_meals WHERE id = :id")
    abstract suspend fun deletePlanned(id: Long)

    @Query("DELETE FROM planned_meals WHERE recipeId = :recipeId")
    abstract suspend fun deletePlannedOfRecipe(recipeId: Long)

    // ---- Shopping list ----

    @Query("SELECT * FROM shopping_items ORDER BY createdAt, id")
    abstract fun observeShopping(): Flow<List<ShoppingItemEntity>>

    @Insert
    abstract suspend fun insertShopping(items: List<ShoppingItemEntity>)

    @Query("UPDATE shopping_items SET checked = :checked WHERE id IN (:ids)")
    abstract suspend fun setShoppingChecked(ids: List<Long>, checked: Boolean)

    @Query("DELETE FROM shopping_items WHERE id IN (:ids)")
    abstract suspend fun deleteShopping(ids: List<Long>)

    @Query("DELETE FROM shopping_items WHERE recipeId = :recipeId")
    abstract suspend fun deleteShoppingOfRecipe(recipeId: Long)

    @Query("DELETE FROM shopping_items WHERE checked = 1")
    abstract suspend fun deleteCheckedShopping()

    @Query("DELETE FROM shopping_items")
    abstract suspend fun deleteAllShopping()

    @Query("UPDATE planned_meals SET day = :day WHERE id = :id")
    abstract suspend fun movePlanned(id: Long, day: Int)

    /** Two planned recipes trade days. */
    @Transaction
    open suspend fun swapPlanned(a: Long, aDay: Int, b: Long, bDay: Int) {
        movePlanned(a, bDay)
        movePlanned(b, aDay)
    }

    @Insert
    abstract suspend fun insertPlannedAll(meals: List<PlannedMealEntity>)
}
