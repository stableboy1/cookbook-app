package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.TextSearch
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TextSearchTest {
    @Test
    fun accentsAndCaseAreIgnored() {
        assertTrue(TextSearch.matches("Crème brûlée", "creme"))
        assertTrue(TextSearch.matches("Eclair", "éclair"))
        assertTrue(TextSearch.matches("Crème brûlée with sugar", "sugar CRÈME"))
        assertFalse(TextSearch.matches("Crème brûlée", "creme soup"))
        assertEquals("eclair", TextSearch.normalize("Éclair"))
        assertEquals("tarte a l'oignon", TextSearch.normalize("Tarte à l'oignon"))
    }
}
