package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.Ingredient
import io.github.stableboy1.cookbook.data.IngredientParser
import kotlin.test.Test
import kotlin.test.assertEquals

class IngredientParserTest {

    private fun line(text: String) = IngredientParser.parseLine(text)

    @Test
    fun amountsAndUnits() {
        assertEquals(Ingredient("200", "gr", "flour"), line("200 gr flour"))
        assertEquals(Ingredient("200", "gr", "flour"), line("200g flour"))
        assertEquals(Ingredient("1.5", "l", "milk"), line("1.5 l milk"))
        assertEquals(Ingredient("2", "tbsp", "olive oil"), line("2 tbsp. olive oil"))
        assertEquals(Ingredient("1/2", "tsp", "salt"), line("1/2 tsp salt"))
    }

    @Test
    fun amountWithoutUnit() {
        assertEquals(Ingredient("2", "", "eggs"), line("2 eggs"))
        assertEquals(Ingredient("2", "", "large eggs"), line("2 large eggs"))
        assertEquals(Ingredient("3", "", "lemons"), line("3 lemons"))   // not "l" + "emons"
        assertEquals(Ingredient("½", "", "onion"), line("½ onion"))
    }

    @Test
    fun fractionsRangesAndDutchUnits() {
        assertEquals(Ingredient("1 1/2", "", "onions"), line("1 1/2 onions"))
        assertEquals(Ingredient("1 1/2", "tsp", "salt"), line("1 1/2 tsp salt"))
        assertEquals(Ingredient("1½", "tsp", "kaneel"), line("1½ tl kaneel"))
        assertEquals(Ingredient("2½", "", "appels"), line("2½ appels"))
        assertEquals(Ingredient("1 à 2", "", "uien"), line("1 à 2 uien"))
        assertEquals(Ingredient("2-3", "tbsp", "olie"), line("2-3 el olie"))
        assertEquals(Ingredient("1", "tbsp", "suiker"), line("1 eetlepel suiker"))
        assertEquals(Ingredient("2", "tsp", "zout"), line("2 theelepels zout"))
        assertEquals(Ingredient("1,5", "kg", "aardappelen"), line("1,5 kg aardappelen"))
        assertEquals(Ingredient("2", "dl", "melk"), line("2 dl melk"))
        assertEquals(Ingredient("1", "pinch", "salt"), line("1 pinch salt"))
        assertEquals(Ingredient("2", "cup", "flour"), line("2 cups flour"))
        assertEquals(Ingredient("3", "piece", "chicken"), line("3 pcs chicken"))
    }

    @Test
    fun plainText() {
        assertEquals(Ingredient("", "", "Salt to taste"), line("Salt to taste"))
        assertEquals(Ingredient("", "", "A pinch of pepper"), line("A pinch of pepper"))
    }

    @Test
    fun listsWithBulletsAndBlankLines() {
        val text = "- 200 gr flour\n\n• 2 eggs\n1. Salt to taste\n  "
        assertEquals(
            listOf(Ingredient("200", "gr", "flour"), Ingredient("2", "", "eggs"), Ingredient("", "", "Salt to taste")),
            IngredientParser.parse(text, structured = true),
        )
        assertEquals(
            listOf(Ingredient("", "", "200 gr flour"), Ingredient("", "", "2 eggs"), Ingredient("", "", "Salt to taste")),
            IngredientParser.parse(text, structured = false),
        )
    }
}
