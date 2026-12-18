package io.github.stableboy1.cookbook.platform

import io.github.stableboy1.cookbook.timer.KitchenTimer

/** Notification texts in the app language (templates use %1$s / %1$d). */
data class TimerTexts(
    val running: String = "Kitchen timers",
    val done: String = "%1\$s is done",
    val more: String = "+%1\$d more",
    val stop: String = "Stop",
)

/** The sound and vibration when a kitchen timer is done. */
interface TimerAlarm {
    /** Starts ringing (does nothing if it already rings). */
    fun start(sound: Boolean, vibrate: Boolean)
    fun stop()

    /**
     * Keeps the phone's own alarms in step with the timers, so a timer still rings when
     * the app is closed or the phone is locked. Called whenever a timer starts, pauses or stops.
     */
    fun schedule(timers: List<KitchenTimer>, sound: Boolean, vibrate: Boolean, texts: TimerTexts) = Unit

    /**
     * A clock in ms that keeps running while the phone sleeps, if the default one doesn't
     * (Safari's page clock pauses when the screen locks). Null = use the default.
     */
    fun clockMillis(): Long? = null
}
