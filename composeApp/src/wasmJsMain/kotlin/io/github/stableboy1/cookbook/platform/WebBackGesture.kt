package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner

/** Feeds the swipe to the navigation, just like Android's own back gesture does. */
@Composable
actual fun rememberBackGesture(): BackGesture? {
    val dispatcher = LocalNavigationEventDispatcherOwner.current?.navigationEventDispatcher ?: return null
    val input = remember(dispatcher) { DirectNavigationEventInput() }
    DisposableEffect(dispatcher, input) {
        dispatcher.addInput(input)
        onDispose { dispatcher.removeInput(input) }
    }
    return remember(input) {
        object : BackGesture {
            private fun event(fraction: Float) = NavigationEvent(progress = fraction, swipeEdge = NavigationEvent.EDGE_LEFT)
            override fun start() = input.backStarted(event(0f))
            override fun progress(fraction: Float) = input.backProgressed(event(fraction))
            override fun complete() = input.backCompleted()
            override fun cancel() = input.backCancelled()
        }
    }
}
