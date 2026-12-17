package io.github.stableboy1.cookbook.platform

/** The sound and vibration when a kitchen timer is done. */
interface TimerAlarm {
    /** Starts ringing (does nothing if it already rings). */
    fun start(sound: Boolean, vibrate: Boolean)
    fun stop()
}
