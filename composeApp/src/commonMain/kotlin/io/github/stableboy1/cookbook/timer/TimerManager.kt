package io.github.stableboy1.cookbook.timer

import io.github.stableboy1.cookbook.platform.TimerAlarm
import io.github.stableboy1.cookbook.platform.TimerTexts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.TimeSource

data class KitchenTimer(
    val id: Long,
    val label: String,
    /** Seconds left when it was last started or paused. */
    val secondsAtStart: Long,
    /** When it was (re)started, in ms on the timer clock; null while paused. */
    val startedAt: Long?,
    /** Seconds left right now (updated every tick). */
    val secondsLeft: Long,
    /** The time it was set to, for Reset. */
    val total: Long = secondsAtStart,
) {
    /** Set but never started (or reset): shows a big Start button. */
    val fresh: Boolean get() = paused && secondsLeft == total
    val running: Boolean get() = startedAt != null && secondsLeft > 0
    val paused: Boolean get() = startedAt == null && secondsLeft > 0
    val done: Boolean get() = secondsLeft <= 0
}

/**
 * Kitchen timers for the whole app (they keep counting while you move between screens).
 * When one reaches zero the alarm rings until it's stopped.
 */
class TimerManager(private val alarm: TimerAlarm) {
    private val clock = TimeSource.Monotonic.markNow()
    private fun now(): Long = alarm.clockMillis() ?: clock.elapsedNow().inWholeMilliseconds

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val _timers = MutableStateFlow<List<KitchenTimer>>(emptyList())
    val timers: StateFlow<List<KitchenTimer>> = _timers.asStateFlow()
    private var ticker: Job? = null
    private var nextId = 1L

    /** From Settings: the alarm sound is off and vibration on by default. */
    var sound = false
    var vibrate = true

    /** Notification texts in the app language (set by the UI). */
    var texts = TimerTexts()

    /** Adds a timer; with [running] false (timers from a step) it waits for Start. */
    fun start(label: String, seconds: Long, running: Boolean = true) {
        if (seconds <= 0) return
        _timers.update { it + KitchenTimer(nextId++, label, seconds, if (running) now() else null, seconds) }
        if (running) ensureTicking()
        schedule()
    }

    /** Back to the time it was set to, paused (also stops the alarm if it was done). */
    fun reset(id: Long) {
        change(id) { it.copy(secondsAtStart = it.total, startedAt = null, secondsLeft = it.total) }
        updateAlarm()
        schedule()
    }

    fun pause(id: Long) {
        tick()
        change(id) { it.copy(secondsAtStart = it.secondsLeft, startedAt = null) }
        schedule()
    }

    fun resume(id: Long) {
        change(id) { it.copy(secondsAtStart = it.secondsLeft, startedAt = now()) }
        ensureTicking()
        schedule()
    }

    /** Catches up after the app comes back to the screen (or a phone alarm went off). */
    fun refresh() {
        tick()
        ensureTicking()
    }

    fun addMinute(id: Long) {
        change(id) { t ->
            val left = t.secondsLeft.coerceAtLeast(0) + 60
            t.copy(secondsAtStart = left, startedAt = if (t.paused) null else now(), secondsLeft = left)
        }
        ensureTicking()
        updateAlarm()
        schedule()
    }

    fun stop(id: Long) {
        _timers.update { list -> list.filterNot { it.id == id } }
        updateAlarm()
        schedule()
    }

    private fun schedule() = alarm.schedule(_timers.value, sound, vibrate, texts)

    private fun change(id: Long, block: (KitchenTimer) -> KitchenTimer) {
        _timers.update { list -> list.map { if (it.id == id) block(it) else it } }
    }

    private fun ensureTicking() {
        if (ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive && _timers.value.any { it.running }) {
                tick()
                delay(250)
            }
            tick()
        }
    }

    private fun tick() {
        val t = now()
        val before = _timers.value.count { it.done }
        _timers.update { list ->
            list.map { timer ->
                val started = timer.startedAt ?: return@map timer
                val left = timer.secondsAtStart - (t - started) / 1000
                if (left <= 0) timer.copy(secondsLeft = 0, startedAt = null) else timer.copy(secondsLeft = left)
            }
        }
        if (_timers.value.count { it.done } != before) schedule()
        updateAlarm()
    }

    private fun updateAlarm() {
        if (_timers.value.any { it.done }) alarm.start(sound, vibrate) else alarm.stop()
    }
}
