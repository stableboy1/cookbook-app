package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.timer.StepTimes
import kotlin.test.Test
import kotlin.test.assertEquals

class StepTimesTest {
    private fun seconds(text: String) = StepTimes.find(text).map { it.seconds }

    @Test
    fun findsTimes() {
        assertEquals(listOf(1200), seconds("Simmer for 20 min."))
        assertEquals(listOf(5400), seconds("Bake 1 h 30 min at 180°C"))
        assertEquals(listOf(600), seconds("Cook 10-12 minutes"))
        assertEquals(listOf(300, 3600), seconds("Laat 5 minuten rusten, dan 1 uur"))
        assertEquals(listOf(5400), seconds("Boil 1½ hours"))
        assertEquals(listOf(30), seconds("Rest 30 sec"))
        assertEquals(emptyList(), seconds("Add 200 ml milk and 2 eggs"))
    }

    @Test
    fun formats() {
        assertEquals("1:02:05", StepTimes.format(3725))
        assertEquals("00:59", StepTimes.format(59))
    }
}
