package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.platform.findVideoLink
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VideoLinkTest {
    @Test
    fun videoLinksAreFound() {
        assertEquals("https://vm.tiktok.com/ZGabc123/", findVideoLink("Creamy pasta 🍝 #recipe https://vm.tiktok.com/ZGabc123/"))
        assertEquals("https://www.instagram.com/reel/C1x2y3/", findVideoLink("https://www.instagram.com/reel/C1x2y3/"))
        assertEquals("https://youtube.com/shorts/abc", findVideoLink("https://youtube.com/shorts/abc"))
    }

    @Test
    fun recipeSitesAreNotVideos() {
        assertNull(findVideoLink("https://www.allrecipes.com/recipe/123/pancakes/"))
        assertNull(findVideoLink("https://www.youtube.com/watch?v=abc"))
        assertNull(findVideoLink("https://evil-tiktok.com.example.org/x"))
    }
}
