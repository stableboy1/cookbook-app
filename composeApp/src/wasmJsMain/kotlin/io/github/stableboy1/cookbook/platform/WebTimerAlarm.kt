package io.github.stableboy1.cookbook.platform

/** Rings while the web app is open (browsers can't wake a closed page; Web Push is for later). */
object WebTimerAlarm : TimerAlarm {
    override fun start(sound: Boolean, vibrate: Boolean) = alarmStartJs(sound, vibrate)
    override fun stop() = alarmStopJs()

    // Wall clock: keeps counting while the iPhone is locked (performance.now() pauses).
    override fun clockMillis(): Long = dateNowJs().toLong()
}

private fun dateNowJs(): Double = js("Date.now()")
