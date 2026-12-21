package io.github.stableboy1.cookbook.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.ui.components.Motion

/** Once per app start, not when coming back to Home. */
private var arrived = false

private const val APART = 50
private const val RISE = 330
private const val CARDS = 8
private const val TOTAL = RISE + APART * CARDS

/**
 * When the app opens, the recipes rise in, one just after the other. The state is the time in
 * milliseconds since [ready] (the recipes are there); pass it to [arriving].
 */
@Composable
internal fun rememberHomeArrival(ready: Boolean): State<Float> {
    val time = remember { Animatable(if (arrived) TOTAL.toFloat() else 0f) }
    LaunchedEffect(ready) {
        if (!ready || arrived) return@LaunchedEffect
        arrived = true
        time.animateTo(TOTAL.toFloat(), tween(TOTAL, easing = LinearEasing))
    }
    return time.asState()
}

/** The card at [index] of the list; cards further down come along with the last one. */
internal fun Modifier.arriving(time: State<Float>, index: Int): Modifier = graphicsLayer {
    val t = time.value
    if (t < TOTAL) {
        val since = t - APART * index.coerceAtMost(CARDS)
        alpha = (since / 200f).coerceIn(0f, 1f)
        translationY = 28.dp.toPx() * (1f - Motion.Soft.transform((since / RISE).coerceIn(0f, 1f)))
    }
}
