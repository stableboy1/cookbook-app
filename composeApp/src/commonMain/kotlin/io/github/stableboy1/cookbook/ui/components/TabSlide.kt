package io.github.stableboy1.cookbook.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Two tabs whose rows sit in one long list with other things above them (a friend's page), so a
 * pager doesn't fit: the rows follow the finger, and the other tab's rows slide in after them.
 */
class TabSlide internal constructor(private val scope: CoroutineScope, private val current: () -> Int, private val select: (Int) -> Unit) {
    /** Where the rows are now, in list widths. */
    internal val shift = Animatable(0f)
    internal var width by mutableStateOf(1f)

    fun show(tab: Int) {
        val from = current()
        if (tab == from) return
        val side = if (tab > from) 1f else -1f
        select(tab)
        scope.launch {
            shift.snapTo((shift.value + side).coerceIn(-1f, 1f))
            settle()
        }
    }

    internal fun drag(pixels: Float) {
        // Only towards the side that has a tab.
        val range = if (current() == 0) -1f..0f else 0f..1f
        scope.launch { shift.snapTo((shift.value + pixels / width).coerceIn(range)) }
    }

    internal fun release(speed: Float, flick: Float) {
        val other = 1 - current()
        val towards = if (other == 1) -1f else 1f
        val far = shift.value * towards > 0.35f
        val flicked = speed * towards > flick && shift.value * towards > 0f
        if (far || flicked) show(other) else scope.launch { settle() }
    }

    private suspend fun settle() {
        shift.animateTo(0f, tween(if (abs(shift.value) < 0.02f) 1 else Motion.PUSH, easing = Motion.Soft))
    }
}

@Composable
fun rememberTabSlide(tab: Int, onSelect: (Int) -> Unit): TabSlide {
    val scope = rememberCoroutineScope()
    val now by rememberUpdatedState(tab)
    val select by rememberUpdatedState(onSelect)
    return remember { TabSlide(scope, { now }, { select(it) }) }
}

/** One row of the tab. */
@Composable
fun SlidingRow(slide: TabSlide, content: @Composable () -> Unit) {
    val flick = with(LocalDensity.current) { 500.dp.toPx() }
    Box(
        Modifier
            .onSizeChanged { slide.width = it.width.coerceAtLeast(1).toFloat() }
            .draggable(rememberDraggableState { slide.drag(it) }, Orientation.Horizontal, onDragStopped = { slide.release(it, flick) })
            .graphicsLayer { translationX = slide.shift.value * size.width },
    ) { content() }
}
