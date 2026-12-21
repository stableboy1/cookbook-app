package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.CaptionParser
import io.github.stableboy1.cookbook.platform.VideoPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CaptionParserTest {

    @Test
    fun headings() {
        val p = CaptionParser.parse(
            """
            Creamy garlic pasta 🍝 ready in 15 minutes!

            Ingredients:
            - 200g spaghetti
            - 3 cloves garlic
            - 100 ml cream
            - salt

            Method:
            1. Cook the pasta.
            2. Fry the garlic in butter.
            3. Add cream and toss.

            #pasta #dinner #easyrecipes
            """.trimIndent(),
        )
        assertEquals("Creamy garlic pasta 🍝 ready in 15 minutes!", p.title)
        assertEquals(4, p.ingredients.size)
        assertEquals("200", p.ingredients[0].quantity)
        assertEquals("gr", p.ingredients[0].unit)
        assertEquals("spaghetti", p.ingredients[0].name)
        assertEquals("salt", p.ingredients[3].name)
        assertEquals(listOf("Cook the pasta.", "Fry the garlic in butter.", "Add cream and toss."), p.steps)
        assertTrue("#" !in p.notes)
    }

    @Test
    fun noHeadings() {
        val p = CaptionParser.parse(
            "Best banana bread\n3 ripe bananas\n250 g flour\n2 eggs\n1. Mash the bananas\n2. Mix everything and bake 50 min at 180°C\nSave this for later!",
        )
        assertEquals("Best banana bread", p.title)
        assertEquals(listOf("bananas", "flour", "eggs").size, p.ingredients.size)
        assertEquals(2, p.steps.size)
        assertEquals("Save this for later!", p.notes)
    }

    @Test
    fun dutchAndEmojiHeadings() {
        val p = CaptionParser.parse("Snelle curry\n\n🛒 Ingrediënten\n2 el currypasta\n400 ml kokosmelk\n\n👩‍🍳 Bereiding\nBak de pasta.\nVoeg de kokosmelk toe.")
        assertEquals("Snelle curry", p.title)
        assertEquals("tbsp", p.ingredients[0].unit)
        assertEquals(2, p.steps.size)
    }

    @Test
    fun plainStoryStaysInNotes() {
        val p = CaptionParser.parse("My grandma's soup. She made it every Sunday. #soup")
        assertEquals("My grandma's soup.", p.title)
        assertTrue(p.ingredients.isEmpty())
        assertTrue(p.steps.isEmpty())
    }

    @Test
    fun instagramShareText() {
        val html = """<html><head><meta property="og:description" content="1,234 likes, 56 comments - chef on May 1, 2026: &quot;Lemon tart&#10;Ingredients:&#10;200 g flour&quot;. ">
            <meta property="og:image" content="https://cdn.example.com/cover.jpg"></head></html>"""
        val info = VideoPage.read(html)!!
        assertEquals("Lemon tart\nIngredients:\n200 g flour", info.caption)
        assertEquals("https://cdn.example.com/cover.jpg", info.coverUrl)
    }

    @Test
    fun youtubeFullDescription() {
        val html = """<meta property="og:title" content="Garlic noodles"><script>var x = {"shortDescription":"Ingredients:\n200g noodles\n\"best\" ever","x":1};</script>"""
        val info = VideoPage.read(html)!!
        assertEquals("Garlic noodles\nIngredients:\n200g noodles\n\"best\" ever", info.caption)
    }

    @Test
    fun tiktokPage() {
        val html = """<link rel="canonical" href="https://www.tiktok.com/@chef.anna/video/7312345678901234567">
            <script>{"itemStruct":{"desc":"Garlic noodles\nIngredients:\n200g noodles #pasta"}}</script>
            <meta property="og:image" content="https://p16.tiktokcdn.com/cover.jpeg">"""
        assertEquals("https://www.tiktok.com/@chef.anna/video/7312345678901234567", VideoPage.tiktokVideoUrl(html))
        val info = VideoPage.read(html)!!
        assertEquals("Garlic noodles\nIngredients:\n200g noodles #pasta", info.caption)
        assertEquals("https://p16.tiktokcdn.com/cover.jpeg", info.coverUrl)
        // Page data spells slashes as \u002F.
        assertEquals(
            "https://www.tiktok.com/@a.b/video/123",
            VideoPage.tiktokVideoUrl("x \"canonical\":\"https:\\u002F\\u002Fwww.tiktok.com\\u002F@a.b\\u002Fvideo\\u002F123\""),
        )
    }
}
