package io.github.stableboy1.cookbook.ui.timer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** A timer that was just started from [from] (a tap in the screen); [id] makes each start its own flight. */
data class TimerFlight(val from: Offset, val id: Int)

/** Remembers where each tap starts, without taking the tap away from what's underneath. */
fun Modifier.trackLastTap(onTap: (Offset) -> Unit): Modifier = pointerInput(Unit) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onTap(down.position)
    }
}

/**
 * A small sage clock that flies in an arc from the tapped time down to the timer bars at the
 * bottom, so you see where the new timer went. Shown on top of the screen; gone after landing.
 */
@Composable
fun FlyingTimer(flight: TimerFlight, onLanded: () -> Unit) {
    val progress = remember(flight.id) { Animatable(0f) }
    LaunchedEffect(flight.id) {
        progress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        onLanded()
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val sizePx = with(density) { 40.dp.toPx() }
        val end = with(density) { Offset(constraints.maxWidth / 2f, constraints.maxHeight - 130.dp.toPx()) }
        // Up a little first, then down to the bar (a quadratic curve).
        val control = Offset((flight.from.x + end.x) / 2f, minOf(flight.from.y, end.y) - with(density) { 80.dp.toPx() })
        val t = progress.value
        val u = 1 - t
        val pos = Offset(
            u * u * flight.from.x + 2 * u * t * control.x + t * t * end.x,
            u * u * flight.from.y + 2 * u * t * control.y + t * t * end.y,
        )
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 6.dp,
            modifier = Modifier
                .offset { IntOffset((pos.x - sizePx / 2).roundToInt(), (pos.y - sizePx / 2).roundToInt()) }
                .size(40.dp)
                .graphicsLayer {
                    val grow = if (t < 0.15f) 0.5f + t / 0.15f * 0.5f else 1f - (t - 0.15f) * 0.35f
                    scaleX = grow
                    scaleY = grow
                    alpha = if (t > 0.9f) (1f - t) * 10f else 1f
                },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Timer, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(22.dp))
            }
        }
    }
}
