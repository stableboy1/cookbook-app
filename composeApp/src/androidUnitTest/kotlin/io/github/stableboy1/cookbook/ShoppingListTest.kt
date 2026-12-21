package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.Aisle
import io.github.stableboy1.cookbook.data.ShoppingAisles
import io.github.stableboy1.cookbook.data.ShoppingItemEntity
import io.github.stableboy1.cookbook.data.ShoppingList
import kotlin.test.Test
import kotlin.test.assertEquals

class ShoppingListTest {

    private fun item(id: Long, quantity: String, unit: String, name: String) =
        ShoppingItemEntity(id = id, quantity = quantity, unit = unit, name = name)

    @Test
    fun mergesPluralsNotesAndPieces() {
        val lines = ShoppingList.combine(listOf(
            item(1, "2", "", "onions"),
            item(2, "1", "piece", "Onion, chopped"),
            item(3, "200", "gr", "flour"),
            item(4, "0,5", "kg", "Flour (sifted)"),
            item(5, "2", "", "tomatoes"),
            item(6, "1", "", "tomato"),
        ))
        assertEquals(3, lines.size)
        val onions = lines.first { it.ids.contains(1) }
        assertEquals("3", onions.amount)
        assertEquals("onions", onions.name)
        assertEquals("700 gr", lines.first { it.ids.contains(3) }.amount)
        assertEquals(listOf(5L, 6L), lines.first { it.ids.contains(5) }.ids)
    }

    @Test
    fun amountsAfterTheName() {
        val lines = ShoppingList.combine(listOf(
            item(1, "", "", "avocado's 2"),
            item(2, "1", "", "Avocado"),
            item(3, "", "", "Milk 200ml"),
            item(4, "3", "dl", "milk"),
            item(5, "", "", "bloem 00"),
            item(6, "", "", "bloem type 55"),
            item(7, "", "", "salt"),
        ))
        assertEquals("2" to "avocado's", lines.first { 1L in it.ids }.let { it.amount to it.name })
        assertEquals("500 ml", lines.first { 3L in it.ids }.amount)
        assertEquals("" to "bloem 00", lines.first { 5L in it.ids }.let { it.amount to it.name })
        assertEquals("" to "bloem type 55", lines.first { 6L in it.ids }.let { it.amount to it.name })
        assertEquals("", lines.first { 7L in it.ids }.amount)
    }

    @Test
    fun aisles() {
        val expected = mapOf(
            "onions" to Aisle.PRODUCE, "ui" to Aisle.PRODUCE, "prei" to Aisle.PRODUCE, "butternut squash" to Aisle.PRODUCE,
            "bloemkool" to Aisle.PRODUCE, "mushrooms" to Aisle.PRODUCE, "bell pepper" to Aisle.PRODUCE,
            "chicken breast" to Aisle.MEAT_FISH, "kipfilet" to Aisle.MEAT_FISH, "rundergehakt" to Aisle.MEAT_FISH, "zalm" to Aisle.MEAT_FISH,
            "eggs" to Aisle.DAIRY, "eieren" to Aisle.DAIRY, "unsalted butter" to Aisle.DAIRY, "zure room" to Aisle.DAIRY, "Crème fraîche" to Aisle.DAIRY,
            "bread" to Aisle.BAKERY, "breadcrumbs" to Aisle.PANTRY, "bloem" to Aisle.PANTRY, "black pepper" to Aisle.PANTRY,
            "chicken stock" to Aisle.PANTRY, "kippenbouillon" to Aisle.PANTRY, "peanut butter" to Aisle.PANTRY, "coconut milk" to Aisle.PANTRY,
            "frozen peas" to Aisle.FROZEN, "white wine" to Aisle.DRINKS, "steak" to Aisle.MEAT_FISH, "ginger" to Aisle.PRODUCE,
            "dishwasher tablets" to Aisle.OTHER,
        )
        expected.forEach { (name, aisle) -> assertEquals(aisle, ShoppingAisles.of(name), name) }
    }
}
