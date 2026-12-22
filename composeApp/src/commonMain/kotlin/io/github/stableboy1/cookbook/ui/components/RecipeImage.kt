package io.github.stableboy1.cookbook.ui.components

import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.size.Precision
import io.github.stableboy1.cookbook.ui.theme.LocalPlaceholder
import kotlin.math.max
import kotlin.math.min

/** The copy in memory of each photo shown so far, by path. */
private val seen = mutableMapOf<String, MemoryCache.Key>()

/** Big enough to be used from memory after Home's smallest card, small enough to read quickly. */
private const val QUICK = 200

/**
 * Shows the recipe photo, or the food-silhouette placeholder when there is none. While [sharp] is
 * false a small copy will do: the one Home already has in memory, so nothing has to be read or decoded.
 */
@Composable
fun RecipeImage(
    photoPath: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    onPainter: (Painter) -> Unit = {},
    sharp: Boolean = true,
) {
    Box(modifier) {
        FoodPlaceholder(Modifier.fillMaxSize())
        if (photoPath != null) {
            val context = LocalPlatformContext.current
            val request = remember(photoPath, sharp) {
                ImageRequest.Builder(context).data(photoPath)
                    .apply { if (sharp) placeholderMemoryCacheKey(seen[photoPath]) else size(QUICK).precision(Precision.INEXACT) }
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onSuccess = {
                    it.result.memoryCacheKey?.let { key -> seen[photoPath] = key }
                    onPainter(it.painter)
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * A flat silhouette of a filled bowl in the theme's own quiet colours, framed like an empty slot
 * in a card album.
 */
@Composable
fun FoodPlaceholder(modifier: Modifier = Modifier) {
    val colors = LocalPlaceholder.current
    Canvas(modifier.background(colors.background)) {
        val side = min(size.width, size.height)
        val u = side / 100f
        val cx = size.width / 2f
        val cy = size.height / 2f
        fun p(x: Float, y: Float) = Offset(cx + (x - 50f) * u, cy + (y - 50f) * u)
        val ink = colors.silhouette

        // Album-slot frame.
        val inset = 7f * u
        drawRoundRect(
            color = colors.frame,
            topLeft = Offset(inset, inset),
            size = Size(size.width - 2 * inset, size.height - 2 * inset),
            cornerRadius = CornerRadius(4f * u),
            style = Stroke(width = max(1f, 1.2f * u)),
        )

        // Heap of food.
        drawCircle(ink, radius = 9f * u, center = p(33f, 56f))
        drawCircle(ink, radius = 12f * u, center = p(42f, 50f))
        drawCircle(ink, radius = 11f * u, center = p(56f, 48f))
        drawCircle(ink, radius = 9f * u, center = p(67f, 55f))

        // Herb sprig on top.
        rotate(degrees = -35f, pivot = p(55f, 34f)) {
            drawOval(ink, topLeft = p(51f, 28f), size = Size(8f * u, 13f * u))
        }
        rotate(degrees = 30f, pivot = p(62f, 37f)) {
            drawOval(ink, topLeft = p(59f, 31f), size = Size(6f * u, 10f * u))
        }

        // Bowl.
        val bowl = Path().apply {
            val a = p(18f, 58f)
            moveTo(a.x, a.y)
            val b = p(82f, 58f)
            lineTo(b.x, b.y)
            val c1 = p(82f, 75f)
            val c2 = p(68f, 82f)
            val e = p(50f, 82f)
            cubicTo(c1.x, c1.y, c2.x, c2.y, e.x, e.y)
            val d1 = p(32f, 82f)
            val d2 = p(18f, 75f)
            cubicTo(d1.x, d1.y, d2.x, d2.y, a.x, a.y)
            close()
        }
        drawPath(bowl, ink)
        drawRoundRect(
            color = ink,
            topLeft = p(16f, 56f),
            size = Size(68f * u, 4f * u),
            cornerRadius = CornerRadius(2f * u),
        )
        drawRoundRect(
            color = ink,
            topLeft = p(39f, 81f),
            size = Size(22f * u, 4f * u),
            cornerRadius = CornerRadius(2f * u),
        )
    }
}
