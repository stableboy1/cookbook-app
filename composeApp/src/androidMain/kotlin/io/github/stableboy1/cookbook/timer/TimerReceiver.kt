package io.github.stableboy1.cookbook.timer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.stableboy1.cookbook.CookbookApplication

/** A timer's phone alarm went off, or "Stop" was tapped on its notification. */
class TimerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(TimerNotifications.EXTRA_ID, -1)
        val timers = (context.applicationContext as? CookbookApplication)?.container?.timers
        when (intent.action) {
            TimerNotifications.ACTION_DONE -> {
                // On screen, the app rings itself.
                if (!AppVisibility.visible) {
                    TimerNotifications.showDone(
                        context, id,
                        intent.getStringExtra(TimerNotifications.EXTRA_TITLE) ?: "",
                        intent.getStringExtra(TimerNotifications.EXTRA_STOP) ?: "Stop",
                        intent.getBooleanExtra(TimerNotifications.EXTRA_SOUND, false),
                        intent.getBooleanExtra(TimerNotifications.EXTRA_VIBRATE, true),
                    )
                }
                runCatching { timers?.refresh() }
            }
            TimerNotifications.ACTION_STOP -> {
                TimerNotifications.cancelDone(context, id)
                runCatching { timers?.stop(id) }
            }
        }
    }
}
