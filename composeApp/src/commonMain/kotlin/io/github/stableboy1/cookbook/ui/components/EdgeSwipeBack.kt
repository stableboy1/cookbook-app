package io.github.stableboy1.cookbook.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * iPhone-style "slide from the left edge to go back" for the web app (Android has its own
 * Back gesture). The page follows the finger; let go past a third of the screen (or flick)
 * and [onBack] runs, otherwise it springs back.
 *
 * [handledInPlace] is asked first: when the page itself wants Back (cooking mode, an open
 * chat, unsaved edits), the page springs back and [onHandleInPlace] gets it instead.
 */
@Composable
fun EdgeSwipeBack(
    enabled: Boolean,
    handledInPlace: () -> Boolean,
    onHandleInPlace: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(1) }
    val edge = with(LocalDensity.current) { 24.dp.toPx() }
    val flick = with(LocalDensity.current) { 600.dp.toPx() }
    val under = MaterialTheme.colorScheme.surfaceVariant
    val currentEnabled by rememberUpdatedState(enabled)
    val currentInPlace by rememberUpdatedState(handledInPlace)
    val currentHandle by rememberUpdatedState(onHandleInPlace)
    val currentBack by rememberUpdatedState(onBack)
    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { width = it.width.coerceAtLeast(1) }
            .drawBehind { if (offset.value > 0f) drawRect(under) }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (!currentEnabled || down.position.x > edge || offset.isRunning) return@awaitEachGesture
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var total = Offset.Zero
                    var dragging = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        total += change.positionChange()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        if (!dragging) {
                            val slop = viewConfiguration.touchSlop
                            if (abs(total.y) > slop && abs(total.y) > abs(total.x)) return@awaitEachGesture
                            if (total.x > slop) dragging = true
                        }
                        if (dragging) {
                            change.consume()
                            val x = total.x.coerceIn(0f, width.toFloat())
                            scope.launch { offset.snapTo(x) }
                        }
                    }
                    if (!dragging) return@awaitEachGesture
                    val speed = tracker.calculateVelocity().x
                    scope.launch {
                        val go = offset.value > width / 3f || speed > flick
                        if (go && currentInPlace()) {
                            offset.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            currentHandle()
                        } else if (go) {
                            offset.animateTo(width.toFloat(), tween(Motion.SHORT))
                            currentBack()
                            offset.snapTo(0f)
                        } else {
                            offset.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                        }
                    }
                }
            },
    ) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                translationX = offset.value
                // The page casts a soft shadow on what's underneath while it slides.
                shadowElevation = if (offset.value > 0f) 24.dp.toPx() else 0f
            },
        ) { content() }
    }
}
