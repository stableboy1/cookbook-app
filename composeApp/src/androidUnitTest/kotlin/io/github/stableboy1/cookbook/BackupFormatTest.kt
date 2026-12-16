package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.BackupFile
import io.github.stableboy1.cookbook.data.BackupRecipe
import io.github.stableboy1.cookbook.data.BackupService
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackupFormatTest {

    @Test
    fun demoFileIsAValidImport() {
        val text = File("../demo/demo-recipes.json").readText()
        val backup = BackupService.parse(text)
        assertEquals(10, backup.recipes.size)
        assertEquals(10, backup.recipes.map { it.title.lowercase() }.toSet().size, "titles must be unique")
        backup.recipes.forEach { recipe ->
            assertTrue(recipe.title.isNotBlank())
            assertTrue(recipe.ingredients.isNotEmpty(), "${recipe.title}: ingredients")
            assertTrue(recipe.steps.isNotEmpty(), "${recipe.title}: steps")
            assertTrue(recipe.tags.isNotEmpty(), "${recipe.title}: tags")
        }
    }

    @Test
    fun exportFormatRoundTrips() {
        val original = BackupFile(
            recipes = listOf(BackupRecipe(title = "Soup", favorite = true, steps = listOf("Boil"), photo = "photos/1.jpg")),
        )
        val text = BackupService.json.encodeToString(BackupFile.serializer(), original)
        assertEquals(original, BackupService.parse(text))
    }

    @Test
    fun createdAtIsOptional() {
        val old = """{"format":"seppes-cookbook","version":1,"recipes":[{"title":"A"}]}"""
        assertNull(BackupService.parse(old).recipes.single().createdAt)
        val original = BackupFile(recipes = listOf(BackupRecipe(title = "Soup", createdAt = 1_700_000_000_000)))
        val text = BackupService.json.encodeToString(BackupFile.serializer(), original)
        assertEquals(1_700_000_000_000, BackupService.parse(text).recipes.single().createdAt)
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val text = """{"format":"seppes-cookbook","version":1,"futureField":true,"recipes":[{"title":"A","newThing":1}]}"""
        assertEquals("A", BackupService.parse(text).recipes.single().title)
    }
}
