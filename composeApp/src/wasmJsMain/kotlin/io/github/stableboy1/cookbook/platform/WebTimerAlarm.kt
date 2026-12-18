package io.github.stableboy1.cookbook.platform

/** Rings while the web app is open (browsers can't wake a closed page; Web Push is for later). */
object WebTimerAlarm : TimerAlarm {
    override fun start(sound: Boolean, vibrate: Boolean) = alarmStartJs(sound, vibrate)
    override fun stop() = alarmStopJs()
}
