package io.github.stableboy1.cookbook.data

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.Junction
import androidx.room3.PrimaryKey
import androidx.room3.Relation

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val photoPath: String?,
    val isFavorite: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
    /** "Extra info": tips and warnings (added in database version 2). */
    @ColumnInfo(defaultValue = "") val notes: String = "",
    /** How many people it's for (database version 3). */
    val servings: Int? = null,
    /** Total time in minutes (database version 3). */
    val totalMinutes: Int? = null,
    /** Database version 4: vegetarian mark, your own rating (1 to 5), difficulty (1 easy, 2 medium, 3 hard). */
    @ColumnInfo(defaultValue = "0") val vegetarian: Boolean = false,
    val myRating: Int? = null,
    val difficulty: Int? = null,
    /** When the recipe page was last opened (ms), for "Continue with". */
    val lastOpenedAt: Long? = null,
)

/** A user-made group of recipes, like "Fancy dinner" (database version 4). */
@Entity(tableName = "collections", indices = [Index(value = ["name"], unique = true)])
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "recipe_collections",
    primaryKeys = ["recipeId", "collectionId"],
    foreignKeys = [
        ForeignKey(entity = RecipeEntity::class, parentColumns = ["id"], childColumns = ["recipeId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CollectionEntity::class, parentColumns = ["id"], childColumns = ["collectionId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("collectionId")],
)
data class RecipeCollectionCrossRef(
    val recipeId: Long,
    val collectionId: Long,
)

/** A recipe planned on a day of the calendar ([day] = days since 1970-01-01). Database version 4. */
@Entity(
    tableName = "planned_meals",
    foreignKeys = [
        ForeignKey(entity = RecipeEntity::class, parentColumns = ["id"], childColumns = ["recipeId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("day"), Index("recipeId")],
)
data class PlannedMealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val day: Int,
    val recipeId: Long,
    val position: Int = 0,
)

@Entity(
    tableName = "ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recipeId")],
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val position: Int,
    val quantity: String,
    val unit: String,
    val name: String,
)

@Entity(
    tableName = "steps",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recipeId")],
)
data class StepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipeId: Long,
    val position: Int,
    val text: String,
)

@Entity(tableName = "tags", indices = [Index(value = ["name"], unique = true)])
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
)

@Entity(
    tableName = "recipe_tags",
    primaryKeys = ["recipeId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("tagId")],
)
data class RecipeTagCrossRef(
    val recipeId: Long,
    val tagId: Long,
)

/** Simple key/value store for small app preferences (e.g. grid or list view). */
@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val settingKey: String,
    val settingValue: String,
)

data class RecipeWithTags(
    @Embedded val recipe: RecipeEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(RecipeTagCrossRef::class, parentColumns = ["recipeId"], entityColumns = ["tagId"]),
    )
    val tags: List<TagEntity>,
)

data class RecipeFull(
    @Embedded val recipe: RecipeEntity,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(RecipeCollectionCrossRef::class, parentColumns = ["recipeId"], entityColumns = ["collectionId"]),
    )
    val collections: List<CollectionEntity>,
    @Relation(parentColumns = ["id"], entityColumns = ["recipeId"])
    val ingredients: List<IngredientEntity>,
    @Relation(parentColumns = ["id"], entityColumns = ["recipeId"])
    val steps: List<StepEntity>,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["id"],
        associateBy = Junction(RecipeTagCrossRef::class, parentColumns = ["recipeId"], entityColumns = ["tagId"]),
    )
    val tags: List<TagEntity>,
)

/** A tag and how many recipes use it (query result, not a table). */
data class TagUsage(
    val id: Long,
    val name: String,
    val recipeCount: Int,
)

/** Everything searchable in one recipe, as one text (query result, not a table). */
data class SearchText(
    val id: Long,
    val text: String,
)

/** A recipe's stored photo (query result, not a table). */
data class RecipePhoto(val id: Long, val photoPath: String?)

/** A collection and how many recipes are in it (query result, not a table). */
data class CollectionUsage(val id: Long, val name: String, val recipeCount: Int)

/** A planned meal with its recipe's title and photo (query result, not a table). */
data class PlannedRow(val id: Long, val day: Int, val recipeId: Long, val title: String, val photoPath: String?, val vegetarian: Boolean, val totalMinutes: Int?)

/** The membership of every recipe, for filtering on Home (query result, not a table). */
data class RecipeCollectionRow(val recipeId: Long, val collectionId: Long)

/** One line on the shopping list: from a recipe ([recipeId]) or typed in (null). */
@Entity(tableName = "shopping_items")
data class ShoppingItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quantity: String = "",
    val unit: String = "",
    val name: String,
    val recipeId: Long? = null,
    val recipeTitle: String? = null,
    @ColumnInfo(defaultValue = "0") val checked: Boolean = false,
    val createdAt: Long = 0,
)
