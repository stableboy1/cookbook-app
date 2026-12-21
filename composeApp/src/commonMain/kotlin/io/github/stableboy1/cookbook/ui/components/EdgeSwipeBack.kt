package io.github.stableboy1.cookbook.ui.components

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import io.github.stableboy1.cookbook.platform.rememberBackGesture
import kotlinx.coroutines.delay
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * iPhone-style "slide from the left edge to go back" for the web app (Android has its own
 * Back gesture). The page follows the finger with the previous page already underneath; let go
 * past a third of the screen (or flick) and it goes back, otherwise it returns.
 *
 * [handledInPlace] is asked first: when the page itself wants Back (cooking mode, an open
 * chat, unsaved edits), it only gives way a little and [onHandleInPlace] gets it on release.
 * [onSwiping] tells when a page really moves along, before it starts and after it has landed.
 */
@Composable
fun EdgeSwipeBack(
    enabled: Boolean,
    handledInPlace: () -> Boolean,
    onHandleInPlace: () -> Unit,
    onSwiping: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val gesture = rememberBackGesture()
    val scope = rememberCoroutineScope()
    /** How far back the page is, 0 to 1. */
    val back = remember { Animatable(0f) }
    /** How far a page that handles Back itself gives way, in pixels. */
    val give = remember { Animatable(0f) }
    var busy by remember { mutableStateOf(false) }
    val edge = with(LocalDensity.current) { 24.dp.toPx() }
    val flick = with(LocalDensity.current) { 600.dp.toPx() }
    val currentEnabled by rememberUpdatedState(enabled)
    val currentInPlace by rememberUpdatedState(handledInPlace)
    val currentHandle by rememberUpdatedState(onHandleInPlace)
    val currentSwiping by rememberUpdatedState(onSwiping)
    Box(
        modifier
            .fillMaxSize()
            .pointerInput(gesture) {
                if (gesture == null) return@pointerInput
                val width = { size.width.coerceAtLeast(1).toFloat() }
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (!currentEnabled || down.position.x > edge || busy) return@awaitEachGesture
                    val tracker = VelocityTracker()
                    tracker.addPosition(down.uptimeMillis, down.position)
                    var total = Offset.Zero
                    var dragging = false
                    var inPlace = false
                    var lifted = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            lifted = true
                            break
                        }
                        total += change.positionChange()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        if (!dragging) {
                            val slop = viewConfiguration.touchSlop
                            if (abs(total.y) > slop && abs(total.y) > abs(total.x)) return@awaitEachGesture
                            if (total.x > slop) {
                                dragging = true
                                busy = true
                                inPlace = currentInPlace()
                                if (!inPlace) {
                                    currentSwiping(true)
                                    gesture.start()
                                }
                            }
                        }
                        if (dragging) {
                            change.consume()
                            val x = total.x.coerceIn(0f, width())
                            if (inPlace) {
                                scope.launch { give.snapTo(x * 0.2f) }
                            } else {
                                scope.launch { back.snapTo(x / width()) }
                                gesture.progress(x / width())
                            }
                        }
                    }
                    if (!dragging) return@awaitEachGesture
                    val speed = tracker.calculateVelocity().x
                    val at = total.x.coerceIn(0f, width()) / width()
                    val go = lifted && (at > 1f / 3f || speed > flick)
                    scope.launch {
                        try {
                            if (inPlace) {
                                if (go) currentHandle()
                                give.animateTo(0f, tween(Motion.SHORT))
                            } else {
                                val end = if (go) 1f else 0f
                                back.snapTo(at)
                                back.animateTo(end, tween(140 + (180 * abs(end - at)).toInt(), easing = Motion.Soft)) { gesture.progress(value) }
                                if (go) gesture.complete() else gesture.cancel()
                            }
                        } finally {
                            back.snapTo(0f)
                            if (!inPlace) {
                                delay(120)   // until the page that left is really gone
                                currentSwiping(false)
                            }
                            busy = false
                        }
                    }
                }
            }
            .drawWithContent {
                drawContent()
                val x = back.value * size.width
                if (x > 0f && back.value < 1f) {
                    // The page underneath is a little darker, with the moving page's shadow on it.
                    drawRect(Color.Black.copy(alpha = 0.14f * (1f - back.value)), size = Size(x, size.height))
                    val shadow = 18.dp.toPx()
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.14f)), startX = x - shadow, endX = x),
                        topLeft = Offset(x - shadow, 0f),
                        size = Size(shadow, size.height),
                    )
                }
            }
            .graphicsLayer { translationX = give.value },
    ) { content() }
}
