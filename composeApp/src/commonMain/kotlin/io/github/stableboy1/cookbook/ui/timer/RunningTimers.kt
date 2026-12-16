package io.github.stableboy1.cookbook.ui.timer

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.timer_done
import io.github.stableboy1.cookbook.resources.timer_pause
import io.github.stableboy1.cookbook.resources.timer_resume
import io.github.stableboy1.cookbook.resources.timer_stop
import io.github.stableboy1.cookbook.timer.KitchenTimer
import io.github.stableboy1.cookbook.timer.StepTimes
import io.github.stableboy1.cookbook.timer.TimerManager
import org.jetbrains.compose.resources.stringResource

private val doneColor = Color(0xFFB5452F)

/** Running timers, stacked above the bottom of the screen. Shows nothing when there are none. */
@Composable
fun RunningTimers(timers: List<KitchenTimer>, manager: TimerManager, modifier: Modifier = Modifier) {
    if (timers.isEmpty()) return
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).animateContentSize(),
    ) {
        timers.forEach { timer -> TimerBar(timer, manager) }
    }
}

@Composable
private fun TimerBar(timer: KitchenTimer, manager: TimerManager) {
    val container = if (timer.done) doneColor else MaterialTheme.colorScheme.primary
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
            Icon(Icons.Filled.Timer, contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(StepTimes.format(timer.secondsLeft), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    if (timer.done) stringResource(Res.string.timer_done, timer.label) else timer.label,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!timer.done) {
                FilledTonalButton(onClick = { manager.addMinute(timer.id) }) { Text("+1 min") }
                IconButton(onClick = { if (timer.paused) manager.resume(timer.id) else manager.pause(timer.id) }) {
                    Icon(
                        if (timer.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = stringResource(if (timer.paused) Res.string.timer_resume else Res.string.timer_pause),
                    )
                }
            }
            IconButton(onClick = { manager.stop(timer.id) }) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.timer_stop))
            }
        }
    }
}
