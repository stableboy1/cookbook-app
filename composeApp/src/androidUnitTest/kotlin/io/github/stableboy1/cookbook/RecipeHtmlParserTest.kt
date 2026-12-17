package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.RecipeHtmlParser
import io.github.stableboy1.cookbook.platform.findRecipeLink
import io.github.stableboy1.cookbook.platform.isAllowedLink
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecipeHtmlParserTest {
    @Test
    fun jsonLdWithGraphSectionsAndEntities() {
        val html = """<script type="application/ld+json">{"@context":"https://schema.org","@graph":[{"@type":"WebPage","name":"x"},
            {"@type":["Recipe"],"name":"Chicken &amp; rice","recipeYield":["4"],"totalTime":"PT1H30M",
            "recipeIngredient":["500 g chicken","&frac12; cup rice"],
            "recipeInstructions":[{"@type":"HowToSection","name":"Prep","itemListElement":[{"@type":"HowToStep","text":"Cut the chicken."}]},
            {"@type":"HowToStep","text":"<p>Cook it.</p>"}]}]}</script>"""
        val recipe = RecipeHtmlParser.parse(html, "https://example.com/r").single()
        assertEquals("Chicken & rice", recipe.title)
        assertEquals(listOf("500 g chicken", "½ cup rice"), recipe.ingredients)
        assertEquals(listOf("Cut the chicken.", "Cook it."), recipe.steps)
        assertTrue("1 h 30 min" in recipe.notes)
        assertTrue("https://example.com/r" in recipe.notes)
        assertEquals(4, recipe.servings)
        assertEquals(90, recipe.totalMinutes)
    }

    @Test
    fun servingsAndTime() {
        assertEquals(6, RecipeHtmlParser.servingsOf("Serves 6-8"))
        assertNull(RecipeHtmlParser.servingsOf("a few"))
        assertEquals(45, RecipeHtmlParser.minutesOf("PT45M"))
        assertEquals(1500, RecipeHtmlParser.minutesOf("P1DT1H"))
        assertNull(RecipeHtmlParser.minutesOf("PT0M"))
        val html = """<script type="application/ld+json">{"@type":"Recipe","name":"Soup","recipeIngredient":["1 l water"],"recipeInstructions":"Boil.","prepTime":"PT10M","cookTime":"PT20M"}</script>"""
        assertEquals(30, RecipeHtmlParser.parse(html).single().totalMinutes)
    }

    @Test
    fun microdataWithSeveralRecipes() {
        val html = """<div itemscope itemtype="http://schema.org/Recipe"><h1 itemprop="name">Pancakes</h1>
            <p itemprop="recipeIngredient">200 g flour</p><p itemprop="recipeIngredient">2 eggs</p>
            <div itemprop="recipeInstructions"><ol><li>Mix.</li><li>Fry &amp; flip.</li></ol></div></div>
            <div itemscope itemtype="http://schema.org/Recipe"><h1 itemprop="name">Soup</h1>
            <div itemprop="ingredients">1 l water<br>Salt</div>
            <div itemprop="recipeInstructions"><p>1. Boil.</p><p>Step 2: Eat</p></div></div>"""
        val recipes = RecipeHtmlParser.parse(html)
        assertEquals(listOf("Pancakes", "Soup"), recipes.map { it.title })
        assertEquals(listOf("Mix.", "Fry & flip."), recipes[0].steps)
        assertEquals(listOf("1 l water", "Salt"), recipes[1].ingredients)
        assertEquals(listOf("Boil.", "Eat"), recipes[1].steps)
    }

    @Test
    fun headingsFallback() {
        val html = """<title>Tomato soup - Site</title><h1>Tomato soup</h1><h2>Ingredients</h2><ul><li>4 tomatoes</li></ul>
            <h2>Bereiding</h2><ol><li>Chop</li><li>Cook</li></ol>"""
        val recipe = RecipeHtmlParser.parse(html).single()
        assertEquals("Tomato soup", recipe.title)
        assertEquals(listOf("4 tomatoes"), recipe.ingredients)
        assertEquals(listOf("Chop", "Cook"), recipe.steps)
    }

    @Test
    fun noRecipe() {
        assertTrue(RecipeHtmlParser.parse("<html><body><p>Hello</p></body></html>").isEmpty())
    }

    @Test
    fun demoFileHasTwoRecipes() {
        val file = listOf(File("../demo/demo-import.html"), File("demo/demo-import.html")).first { it.exists() }
        assertEquals(2, RecipeHtmlParser.parse(file.readText()).size)
    }

    @Test
    fun links() {
        assertEquals("https://example.com/r?id=1", findRecipeLink("Look at this! http://example.com/r?id=1."))
        assertEquals("https://www.example.com/soup", findRecipeLink("www.example.com/soup"))
        assertNull(findRecipeLink("just some words"))
        assertFalse(isAllowedLink("https://user:pw@example.com/"))
        assertFalse(isAllowedLink("https://localhost/x"))
        assertFalse(isAllowedLink("https://example.com:8080/x"))
        assertFalse(isAllowedLink("file:///sdcard/x.html"))
        assertFalse(isAllowedLink("javascript:alert(1)"))
        assertTrue(isAllowedLink("https://example.com:443/x"))
    }

    @Test
    fun photoLinks() {
        val html = """<html><head><meta property="og:image" content="https://cdn.site.com/og.jpg">
            <script type="application/ld+json">{"@type":"Recipe","name":"Soup","image":[{"@type":"ImageObject","url":"https://cdn.site.com/soup.jpg"},"/img/soup2.jpg"],
            "recipeIngredient":["1 onion"],"recipeInstructions":"Cook."}</script></head>
            <body><img src="/logo.png"><img src="photos/step1.jpg" width="600"><img src="tiny.jpg" width="50">
            <img src="http://other.com/a.webp"><img src="https://192.168.1.1:8080/x.jpg"></body></html>"""
        val recipe = RecipeHtmlParser.parse(html, "https://www.site.com/recipes/soup?x=1").single()
        assertEquals(
            listOf(
                "https://cdn.site.com/soup.jpg",
                "https://www.site.com/img/soup2.jpg",
                "https://cdn.site.com/og.jpg",
                "https://www.site.com/recipes/photos/step1.jpg",
                "https://other.com/a.webp",
            ),
            recipe.imageUrls,
        )
    }
}
