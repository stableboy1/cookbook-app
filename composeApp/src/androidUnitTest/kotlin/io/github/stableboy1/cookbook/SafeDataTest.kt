package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.platform.CookbookBackupAgent
import io.github.stableboy1.cookbook.social.PostRecipe
import io.github.stableboy1.cookbook.social.RecipeUpload
import io.github.stableboy1.cookbook.social.SharedIds
import io.github.stableboy1.cookbook.social.SharedIds.Copy
import io.github.stableboy1.cookbook.social.emailInToken
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SafeDataTest {
    private val phone = 7L
    private val tablet = SharedIds.MAX_DEVICE

    private fun recipe(id: Long, title: String, updatedAt: Long = id) =
        RecipeUpload(id, updatedAt, title, PostRecipe(), photo = { null })

    private fun copy(device: Long, id: Long, title: String, updatedAt: Long = id) =
        Copy(SharedIds.serverId(device, id), updatedAt, title)

    @Test
    fun aDeviceLeavesTheCopiesOfAnotherDeviceAlone() {
        val server = listOf(copy(phone, 1, "Soup"), copy(phone, 2, "Pasta"))
        assertEquals(emptySet(), SharedIds.plan(tablet, emptyList(), server), "a new, empty device")
        assertEquals(emptySet(), SharedIds.plan(tablet, listOf(recipe(1, "Cake")), server), "same number, other recipe")
    }

    @Test
    fun aRecipeDeletedHereGoesOnlineToo() {
        val server = listOf(copy(phone, 1, "Soup"), copy(phone, 2, "Pasta"), copy(tablet, 9, " soup"), copy(tablet, 3, "Cake"))
        assertEquals(
            setOf(SharedIds.serverId(phone, 1), SharedIds.serverId(tablet, 9)),
            SharedIds.plan(phone, listOf(recipe(2, "Pasta")), server),
        )
    }

    @Test
    fun oldCopiesMoveToTheDeviceThatMadeThem() {
        val server = listOf(copy(0, 1, "Soup"), copy(0, 2, "Old name", updatedAt = 5), copy(0, 3, "From the tablet"))
        val here = listOf(recipe(1, "Soup", updatedAt = 99), recipe(2, "New name", updatedAt = 5), recipe(3, "Cake", updatedAt = 8))
        assertEquals(setOf(1L, 2L), SharedIds.plan(phone, here, server))
    }

    @Test
    fun numbersStayExactInJson() {
        assertTrue(SharedIds.serverId(SharedIds.MAX_DEVICE, 0xFFFF_FFFFL) < (1L shl 53))
        assertEquals(phone, SharedIds.deviceOf(SharedIds.serverId(phone, 12)))
        assertEquals(0, SharedIds.deviceOf(12))
    }

    @Test
    fun aRecipeOnTwoDevicesShowsOnce() {
        val rows = listOf(copy(phone, 1, "Soup", 1), copy(tablet, 4, "soup ", 2), copy(phone, 2, "Bread", 1), copy(phone, 3, "Bread", 2))
        val shown = SharedIds.withoutDoubles(rows, { it.serverId }, { it.title }, { it.updatedAt })
        assertEquals(listOf(rows[1], rows[2], rows[3]), shown)
    }

    @Test
    fun googleBackupKeepsRecipesAndThePhotosThatFit() {
        val mb = 1024L * 1024
        val photos = List(60) { mb }
        val kept = CookbookBackupAgent.fitting(photos, 25 * mb / 10 * 9 - 2 * mb) { it }
        assertEquals(20, kept.size)
        assertEquals(60, CookbookBackupAgent.fitting(photos, Long.MAX_VALUE) { it }.size)
        assertEquals(0, CookbookBackupAgent.fitting(photos, -1) { it }.size)
    }

    @Test
    fun readsTheEmailInASignInLink() {
        val payload = Base64.UrlSafe.encode("""{"sub":"1","email":"ana@example.com"}""".encodeToByteArray()).trimEnd('=')
        assertEquals("ana@example.com", emailInToken("head.$payload.sign"))
        assertNull(emailInToken("nonsense"))
        assertNull(emailInToken("a.b.c"))
    }
}
