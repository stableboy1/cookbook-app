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
    fun findsSpokenTimes() {
        assertEquals(listOf(60), seconds("Bak 1 minuut"))
        assertEquals(listOf(300), seconds("Laat 5 minuutjes rusten"))
        assertEquals(listOf(900), seconds("Laat een kwartier sudderen"))
        assertEquals(listOf(2700, 2700), seconds("Na 3 kwartier omroeren, nog drie kwartier garen"))
        assertEquals(listOf(1800, 1800, 1800), seconds("Een half uur, een halfuurtje of half an hour"))
        assertEquals(listOf(5400), seconds("Stoof anderhalf uur"))
        assertEquals(listOf(5400), seconds("Bake an hour and a half"))
        assertEquals(listOf(7200), seconds("Laat 2 uurtjes staan"))
        assertEquals(listOf(3600, 600), seconds("Een uurtje in de oven, dan 10 min rusten"))
        assertEquals(emptyList(), seconds("Snijd in kwarten en voeg een half ei toe"))
        val text = "Laat een kwartier staan"
        assertEquals("een kwartier", text.substring(StepTimes.find(text).single().range))
    }

    @Test
    fun formats() {
        assertEquals("1:02:05", StepTimes.format(3725))
        assertEquals("00:59", StepTimes.format(59))
    }
}
