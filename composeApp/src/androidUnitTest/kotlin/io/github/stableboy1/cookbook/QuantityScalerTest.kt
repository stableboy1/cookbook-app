package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.QuantityScaler
import io.github.stableboy1.cookbook.data.QuantityScaler.scale
import kotlin.test.Test
import kotlin.test.assertEquals

class QuantityScalerTest {
    @Test
    fun scalesAmounts() {
        assertEquals("400", scale("200", 2.0))
        assertEquals("100", scale("200", 0.5))
        assertEquals("3", scale("1 1/2", 2.0))
        assertEquals("1½", scale("½", 3.0))
        assertEquals("4-6", scale("2-3", 2.0))
        assertEquals("2 à 4", scale("1 à 2", 2.0))
        assertEquals("¾", scale("1,5", 0.5))
        assertEquals("1,3", scale("2,6", 0.5))
        assertEquals("4½", scale("1½", 3.0))
        assertEquals("1", scale("1/3", 3.0))
        assertEquals("0.3", scale("0.6", 0.5))
        assertEquals("400ml", scale("200ml", 2.0))
        assertEquals("400 ml", scale("200 ml", 2.0))
        assertEquals("4-6 tbsp", scale("2-3 tbsp", 2.0))
        assertEquals("1 kg", scale("½ kg", 2.0))
    }

    @Test
    fun scalesAmountsInsideText() {
        assertEquals("Milk 400ml", QuantityScaler.scaleInText("Milk 200ml", 2.0))
        assertEquals("melk (100 ml)", QuantityScaler.scaleInText("melk (200 ml)", 0.5))
        assertEquals("bake at 180 degrees", QuantityScaler.scaleInText("bake at 180 degrees", 2.0))
        assertEquals("2 large eggs", QuantityScaler.scaleInText("2 large eggs", 3.0))
    }

    @Test
    fun leavesTextAlone() {
        assertEquals("a pinch", scale("a pinch", 2.0))
        assertEquals("2 large", scale("2 large", 2.0))
        assertEquals("", scale("", 2.0))
        assertEquals("200", scale("200", 1.0))
    }

    @Test
    fun halvesReadAsFractions() {
        assertEquals("½", QuantityScaler.pretty("0.5"))
        assertEquals("1½ l melk", QuantityScaler.pretty("1,5 l melk"))
        assertEquals("2¼", QuantityScaler.pretty("2.25"))
        assertEquals("1.55", QuantityScaler.pretty("1.55"))
        assertEquals("12.50.3", QuantityScaler.pretty("12.50.3"))
        assertEquals("200", QuantityScaler.pretty("200"))
    }
}
