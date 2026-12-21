package io.github.stableboy1.cookbook.ui.components

import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter

/**
 * An online photo (Feed, comments, a friend's recipes): a soft shine moves over the space
 * while it loads, then the photo fades in. No blank grey boxes.
 */
@Composable
fun ShimmerImage(
    model: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onPainter: (Painter) -> Unit = {},
) {
    var loaded by remember(model) { mutableStateOf(false) }
    val shown by animateFloatAsState(if (loaded) 1f else 0f, tween(Motion.MEDIUM))
    Box(modifier) {
        if (shown < 1f) Shimmer(Modifier.matchParentSize())
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onState = { state ->
                loaded = state is AsyncImagePainter.State.Success
                if (state is AsyncImagePainter.State.Success) onPainter(state.painter)
            },
            modifier = Modifier.fillMaxSize().alpha(shown),
        )
    }
}

/** A moving band of light over a soft base colour, for anything still loading. */
@Composable
fun Shimmer(modifier: Modifier = Modifier) {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val light = MaterialTheme.colorScheme.surfaceContainerLowest
    val t = rememberInfiniteTransition()
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart))
    Box(
        modifier.drawBehind {
            val band = size.width * 0.6f
            val x = -band + p * (size.width + 2 * band)
            drawRect(base)
            drawRect(Brush.linearGradient(listOf(base, light, base), start = Offset(x - band / 2, 0f), end = Offset(x + band / 2, size.height / 3)))
        },
    )
}
