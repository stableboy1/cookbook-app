package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.TagSuggester
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TagSuggesterTest {
    private fun known(title: String, ingredients: List<String>, vararg tags: String) =
        TagSuggester.Known(TagSuggester.words(title, ingredients), tags.toList())

    private val cookbook = listOf(
        known("Spaghetti carbonara", listOf("spaghetti", "eggs", "pancetta", "parmesan"), "Pasta", "Italian", "Dinner"),
        known("Penne arrabbiata", listOf("penne", "tomatoes", "chili", "garlic"), "Pasta", "Italian", "Vegetarian"),
        known("Banana bread", listOf("bananas", "flour", "sugar", "eggs"), "Baking", "Breakfast"),
    )

    @Test
    fun tagNameInTitleComesFirst() {
        val s = TagSuggester.suggest("Pasta with pesto", listOf("basil", "parmesan", "pine nuts"), emptyList(), cookbook)
        assertEquals("Pasta", s.first())
        assertTrue("Italian" in s)
    }

    @Test
    fun chosenTagsAndUnrelatedOnesAreLeftOut() {
        val s = TagSuggester.suggest("Spaghetti bolognese", listOf("spaghetti", "minced beef"), listOf("pasta"), cookbook)
        assertTrue("Pasta" !in s)
        assertTrue("Baking" !in s)
        assertTrue("Italian" in s)
    }

    @Test
    fun nothingForAnEmptyRecipe() {
        assertEquals(emptyList(), TagSuggester.suggest("", emptyList(), emptyList(), cookbook))
    }
}
