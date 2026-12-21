package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.CaptionParser
import io.github.stableboy1.cookbook.data.PageText
import io.github.stableboy1.cookbook.platform.TextBlock
import io.github.stableboy1.cookbook.platform.TextLine
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageTextTest {

    /** A block at x..x+width, y; each line 20 px high; a line's width is its length × 8 px (or [full]). */
    private fun block(x: Float, y: Float, vararg lines: String, full: Float? = null): TextBlock {
        val tl = lines.map { TextLine(it, x, x + (full?.takeIf { _ -> it.length > 30 } ?: (it.length * 8f))) }
        return TextBlock(tl, x, y, tl.maxOf { it.right }, y + lines.size * 20f)
    }

    @Test
    fun twoFacingPagesAreReadLeftThenRight() {
        // Blocks come back in a mixed order, as text readers do.
        val blocks = listOf(
            block(900f, 100f, "Bereiding"),
            block(100f, 100f, "Pannenkoeken"),
            block(900f, 140f, "1. Meng de bloem met de melk."),
            block(100f, 140f, "Ingrediënten"),
            block(100f, 170f, "250 g bloem", "500 ml melk", "3 eieren"),
            block(900f, 200f, "2. Bak ze goudbruin."),
        )
        val text = PageText.join(listOf(blocks))
        assertEquals(
            listOf("Pannenkoeken", "Ingrediënten", "250 g bloem", "500 ml melk", "3 eieren", "Bereiding", "1. Meng de bloem met de melk.", "2. Bak ze goudbruin."),
            text.lines().filter { it.isNotBlank() },
        )
        val parsed = CaptionParser.parse(text)
        assertEquals("Pannenkoeken", parsed.title)
        assertEquals(3, parsed.ingredients.size)
        assertEquals(listOf("Meng de bloem met de melk.", "Bak ze goudbruin."), parsed.steps)
    }

    @Test
    fun wrappedLinesAreJoinedButListsStaySeparate() {
        val step = block(
            100f, 100f,
            "1 Heat the oven to 180°C and grease a baking",
            "tin. Mix the butter and sugar until pale and fluffy,",
            "about 5 minutes.",
            "2 Beat in the eggs one at a time and fold in the",
            "flour. Bake for",
            full = 400f,
        )
        assertEquals(
            "1 Heat the oven to 180°C and grease a baking tin. Mix the butter and sugar until pale and fluffy, about 5 minutes.\n" +
                "2 Beat in the eggs one at a time and fold in the flour. Bake for",
            PageText.paragraph(step),
        )
        val list = block(100f, 100f, "200 g flour", "2 eggs", "salt and pepper", "1 tbsp oil")
        assertEquals("200 g flour\n2 eggs\nsalt and pepper\n1 tbsp oil", PageText.paragraph(list))
        // A word broken over two lines with a hyphen.
        val hyphen = block(100f, 100f, "Snijd de ui en de wortel in klei-", "ne stukjes.", full = 400f)
        assertEquals("Snijd de ui en de wortel in kleine stukjes.", PageText.paragraph(hyphen))
    }

    @Test
    fun aWrappedTimeIsNotANewStep() {
        val step = block(100f, 100f, "Simmer the sauce gently over a low heat for about", "20 minutes until thick.", full = 400f)
        assertEquals("Simmer the sauce gently over a low heat for about 20 minutes until thick.", PageText.paragraph(step))
    }

    @Test
    fun severalPagesAreJoinedInOrder() {
        val page1 = listOf(block(100f, 50f, "Lasagne"), block(100f, 100f, "Ingredients"), block(100f, 130f, "500 g mince", "1 onion"))
        val page2 = listOf(block(100f, 50f, "Method"), block(100f, 100f, "1. Brown the mince."), block(100f, 140f, "2. Layer and bake."))
        val parsed = CaptionParser.parse(PageText.join(listOf(page1, page2)))
        assertEquals("Lasagne", parsed.title)
        assertEquals(2, parsed.ingredients.size)
        assertEquals(2, parsed.steps.size)
        assertTrue(PageText.join(emptyList()).isEmpty())
    }

    /** One line of text as a block, as the web reader returns it. */
    private fun ocr(l: Float, t: Float, r: Float, b: Float, text: String) = TextBlock(listOf(TextLine(text, l, r)), l, t, r, b)

    @Test
    fun realTesseractOutputOfTwoColumns() {
        // What Tesseract read from a test photo: ingredients on the left, steps on the right, mixed by line.
        val blocks = listOf(
            ocr(121f, 129f, 387f, 161f, "Pannenkoeken"),
            ocr(121f, 246f, 271f, 273f, "Ingrediénten"),
            ocr(1301f, 246f, 1417f, 273f, "Bereiding"),
            ocr(121f, 296f, 270f, 323f, "250 g bloem"),
            ocr(1303f, 296f, 1945f, 323f, "1. Meng de bloem met het zout en maak een kuiltje in"),
            ocr(122f, 346f, 272f, 373f, "500 ml melk"),
            ocr(1300f, 346f, 1940f, 373f, "het midden. Klop de eieren erdoor en voeg al roerend"),
            ocr(121f, 396f, 215f, 423f, "3 eieren"),
            ocr(1301f, 396f, 1677f, 423f, "de melk toe tot een glad beslag."),
            ocr(121f, 446f, 260f, 473f, "snuifje zout"),
            ocr(1301f, 446f, 1742f, 473f, "2. Laat het beslag 30 minuten rusten."),
            ocr(120f, 496f, 350f, 523f, "boter om te bakken"),
            ocr(1301f, 496f, 1848f, 523f, "3. Smelt een klontje boter in de pan en bak de"),
            ocr(1301f, 546f, 1610f, 573f, "pannenkoeken goudbruin."),
        )
        val parsed = CaptionParser.parse(PageText.join(listOf(blocks)))
        assertEquals("Pannenkoeken", parsed.title)
        assertEquals(listOf("bloem", "melk", "eieren", "snuifje zout", "boter om te bakken"), parsed.ingredients.map { it.name })
        assertEquals(
            listOf(
                "Meng de bloem met het zout en maak een kuiltje in het midden. Klop de eieren erdoor en voeg al roerend de melk toe tot een glad beslag.",
                "Laat het beslag 30 minuten rusten.",
                "Smelt een klontje boter in de pan en bak de pannenkoeken goudbruin.",
            ),
            parsed.steps,
        )
    }
}
