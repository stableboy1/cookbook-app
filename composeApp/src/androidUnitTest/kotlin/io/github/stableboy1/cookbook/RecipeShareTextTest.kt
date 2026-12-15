package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.Ingredient
import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.data.RecipeShareText
import io.github.stableboy1.cookbook.data.ShareLabels
import kotlin.test.Test
import kotlin.test.assertEquals

class RecipeShareTextTest {
    private val labels = ShareLabels("Ingrediënten", "Stappen", "Extra info", "— uit Seppe’s cookbook", mapOf("tbsp" to "el"))

    private val recipe = Recipe(
        id = 1,
        title = "Chicken curry ",
        photoPath = null,
        isFavorite = false,
        ingredients = listOf(
            Ingredient("500", "gr", "chicken"),
            Ingredient("2", "tbsp", "curry paste"),
            Ingredient("", "", "Salt to taste"),
        ),
        steps = listOf("Fry the onion.", "Simmer 20 min."),
        notes = "Cook the chicken 15 minutes.",
        tags = listOf("Dinner", "Quick"),
    )

    @Test
    fun fullRecipe() {
        assertEquals(
            """
            Chicken curry
            Dinner · Quick

            Ingrediënten
            • 500 gr chicken
            • 2 el curry paste
            • Salt to taste

            Stappen
            1. Fry the onion.
            2. Simmer 20 min.

            Extra info
            Cook the chicken 15 minutes.

            — uit Seppe’s cookbook
            """.trimIndent(),
            RecipeShareText.build(recipe, labels, includeExtraInfo = true),
        )
    }

    @Test
    fun titleOnlyWithoutExtraInfo() {
        val bare = recipe.copy(ingredients = emptyList(), steps = emptyList(), tags = emptyList())
        assertEquals("Chicken curry\n\n— uit Seppe’s cookbook", RecipeShareText.build(bare, labels, includeExtraInfo = false))
    }
}
