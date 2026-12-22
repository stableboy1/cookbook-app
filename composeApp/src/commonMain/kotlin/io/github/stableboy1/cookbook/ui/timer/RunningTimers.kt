package io.github.stableboy1.cookbook.ui.timer

import io.github.stableboy1.cookbook.ui.components.popIn
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.timer_done
import io.github.stableboy1.cookbook.resources.timer_pause
import io.github.stableboy1.cookbook.resources.timer_reset
import io.github.stableboy1.cookbook.resources.timer_resume
import io.github.stableboy1.cookbook.resources.timer_start
import io.github.stableboy1.cookbook.resources.timer_stop
import io.github.stableboy1.cookbook.timer.KitchenTimer
import io.github.stableboy1.cookbook.timer.StepTimes
import io.github.stableboy1.cookbook.timer.TimerManager
import kotlin.math.PI
import kotlin.math.sin
import org.jetbrains.compose.resources.stringResource

private val doneColor = Color(0xFFB5452F)

/** Running timers, stacked above the bottom of the screen. Shows nothing when there are none. */
@Composable
fun RunningTimers(timers: List<KitchenTimer>, manager: TimerManager, modifier: Modifier = Modifier) {
    // Timers already running when this screen opened stay still; new ones pop in (where the clock lands).
    val known = remember { timers.map { it.id }.toSet() }
    if (timers.isEmpty()) return
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).animateContentSize(),
    ) {
        timers.forEach { timer ->
            key(timer.id) {
                Box(Modifier.popIn(timer.id !in known)) { TimerBar(timer, manager) }
            }
        }
    }
}

@Composable
private fun TimerBar(timer: KitchenTimer, manager: TimerManager) {
    val container = if (timer.done) doneColor else MaterialTheme.colorScheme.primary
    Box {
    if (timer.done) {
        // A soft ring pulses out around the whole bar until it's stopped.
        val t = rememberInfiniteTransition()
        val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart))
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = 1f + p * 0.06f
                    scaleY = 1f + p * 0.35f
                    alpha = (1f - p) * 0.55f
                }
                .background(doneColor, MaterialTheme.shapes.extraLarge),
        )
    }
    Surface(
        color = container,
        contentColor = Color.White,
        shape = MaterialTheme.shapes.extraLarge,
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth().clickable(enabled = timer.done) { manager.stop(timer.id) },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        ) {
            TimerIcon(done = timer.done)
            Column(Modifier.weight(1f)) {
                Text(StepTimes.format(timer.secondsLeft), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                Text(
                    if (timer.done) stringResource(Res.string.timer_done, timer.label) else timer.label,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (timer.fresh) {
                // A timer from a step waits until you're ready.
                FilledTonalButton(onClick = { manager.resume(timer.id) }) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                    Text(stringResource(Res.string.timer_start))
                }
            } else if (!timer.done) {
                // Running: +1 min. Paused: back to the time it was set to (Reset).
                if (timer.paused) {
                    IconButton(onClick = { manager.reset(timer.id) }) {
                        Icon(Icons.Outlined.Replay, contentDescription = stringResource(Res.string.timer_reset))
                    }
                } else {
                    FilledTonalButton(onClick = { manager.addMinute(timer.id) }, contentPadding = PaddingValues(horizontal = 12.dp)) { Text("+1 min") }
                }
                IconButton(onClick = { if (timer.paused) manager.resume(timer.id) else manager.pause(timer.id) }) {
                    Icon(
                        if (timer.paused) Icons.Outlined.PlayArrow else Icons.Outlined.Pause,
                        contentDescription = stringResource(if (timer.paused) Res.string.timer_resume else Res.string.timer_pause),
                    )
                }
            }
            if (timer.done) {
                IconButton(onClick = { manager.reset(timer.id) }) {
                    Icon(Icons.Outlined.Replay, contentDescription = stringResource(Res.string.timer_reset))
                }
            }
            IconButton(onClick = { manager.stop(timer.id) }) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.timer_stop))
            }
        }
    }
    }
}

/**
 * While a timer is done, the edges of the screen glow softly in time with the bar, so you
 * notice it from across the kitchen (the web app on iPhone can't vibrate). Touches pass through.
 */
@Composable
fun TimerDoneGlow(manager: TimerManager) {
    val timers by manager.timers.collectAsState()
    if (timers.none { it.done }) return
    val t = rememberInfiniteTransition()
    val strength by t.animateFloat(0.15f, 0.75f, infiniteRepeatable(tween(700), RepeatMode.Reverse))
    Box(
        Modifier.fillMaxSize().drawBehind {
            val band = 36.dp.toPx()
            val c = doneColor.copy(alpha = strength * 0.6f)
            val clear = doneColor.copy(alpha = 0f)
            drawRect(Brush.verticalGradient(listOf(c, clear), 0f, band), size = Size(size.width, band))
            drawRect(Brush.verticalGradient(listOf(clear, c), size.height - band, size.height), Offset(0f, size.height - band), Size(size.width, band))
            drawRect(Brush.horizontalGradient(listOf(c, clear), 0f, band), size = Size(band, size.height))
            drawRect(Brush.horizontalGradient(listOf(clear, c), size.width - band, size.width), Offset(size.width - band, 0f), Size(band, size.height))
            drawRect(doneColor.copy(alpha = strength), style = Stroke(4.dp.toPx()))
        },
    )
}

/** Rings when done: the icon wiggles like a bell and a soft ring pulses out behind it. */
@Composable
private fun TimerIcon(done: Boolean) {
    if (!done) {
        Icon(Icons.Outlined.Timer, contentDescription = null)
        return
    }
    val t = rememberInfiniteTransition()
    val wiggle by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(28.dp)) {
        Box(
            Modifier
                .size(28.dp)
                .graphicsLayer {
                    val p = wiggle
                    scaleX = 0.8f + p * 0.7f
                    scaleY = scaleX
                    alpha = (1f - p) * 0.5f
                }
                .background(Color.White, CircleShape),
        )
        Icon(
            Icons.Outlined.Timer,
            contentDescription = null,
            modifier = Modifier.graphicsLayer {
                // A quick shake in the first third of each cycle, then still.
                val p = wiggle
                rotationZ = if (p < 0.33f) sin(p / 0.33f * 4f * PI.toFloat()) * 14f else 0f
            },
        )
    }
}
