package io.github.stableboy1.cookbook.timer

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.stableboy1.cookbook.MainActivity
import io.github.stableboy1.cookbook.R
import io.github.stableboy1.cookbook.platform.TimerTexts

/** True while the app is on screen: then the app itself rings, not a notification. */
object AppVisibility {
    @Volatile var visible = false
}

/**
 * Phone alarms and notifications for kitchen timers, so they keep counting and ring
 * when the app is closed or the phone is locked.
 */
object TimerNotifications {
    private const val RUNNING_ID = 4100
    private const val DONE_BASE = 4200
    private const val CHANNEL_RUNNING = "timers_running"
    private val VIBRATION = longArrayOf(0, 600, 400, 600, 400, 600)

    const val ACTION_DONE = "io.github.stableboy1.cookbook.TIMER_DONE"
    const val ACTION_STOP = "io.github.stableboy1.cookbook.TIMER_STOP"
    const val EXTRA_ID = "id"
    const val EXTRA_TITLE = "title"
    const val EXTRA_STOP = "stop"
    const val EXTRA_SOUND = "sound"
    const val EXTRA_VIBRATE = "vibrate"

    private val scheduled = mutableSetOf<Long>()

    /** A "done" notification may be showing (true at start: it may be from before the app restarted). */
    @Volatile private var mayShowDone = true

    private fun canNotify(context: Context) =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 0,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun receiverIntent(context: Context, action: String, id: Long) =
        Intent(context, TimerReceiver::class.java).setAction(action).putExtra(EXTRA_ID, id)

    fun schedule(context: Context, timers: List<KitchenTimer>, sound: Boolean, vibrate: Boolean, texts: TimerTexts) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val running = timers.filter { it.running }
        // Cancel alarms of timers that were paused, stopped or are done.
        (scheduled - running.map { it.id }.toSet()).forEach { id ->
            alarms.cancel(donePending(context, id, null, null, sound, vibrate))
            scheduled.remove(id)
        }
        running.forEach { t ->
            val at = now + t.secondsLeft * 1000
            val title = runCatching { texts.done.format(t.label) }.getOrDefault(t.label)
            val pi = donePending(context, t.id, title, texts.stop, sound, vibrate)
            runCatching {
                if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
                    alarms.setAlarmClock(AlarmManager.AlarmClockInfo(at, openApp(context)), pi)
                } else {
                    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                }
                scheduled += t.id
            }
        }
        showRunning(context, running, now, texts)
    }

    private fun donePending(
        context: Context, id: Long, title: String?, stop: String?, sound: Boolean, vibrate: Boolean,
    ): PendingIntent = PendingIntent.getBroadcast(
        context, id.toInt(),
        receiverIntent(context, ACTION_DONE, id)
            .putExtra(EXTRA_TITLE, title).putExtra(EXTRA_STOP, stop)
            .putExtra(EXTRA_SOUND, sound).putExtra(EXTRA_VIBRATE, vibrate),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /** A quiet notification with a countdown while timers run. */
    private fun showRunning(context: Context, running: List<KitchenTimer>, now: Long, texts: TimerTexts) {
        val manager = NotificationManagerCompat.from(context)
        val next = running.minByOrNull { it.secondsLeft }
        if (next == null || !canNotify(context)) {
            manager.cancel(RUNNING_ID)
            return
        }
        if (Build.VERSION.SDK_INT >= 26) {
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(
                NotificationChannel(CHANNEL_RUNNING, texts.running, NotificationManager.IMPORTANCE_LOW)
                    .apply { setShowBadge(false) },
            )
        }
        val more = running.size - 1
        val notification = NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(next.label)
            .setContentText(if (more > 0) runCatching { texts.more.format(more) }.getOrDefault("") else texts.running)
            .setWhen(now + next.secondsLeft * 1000)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(openApp(context))
            .build()
        runCatching { manager.notify(RUNNING_ID, notification) }
    }

    /** "Pasta is done": rings and vibrates until stopped (only while the app is not on screen). */
    fun showDone(context: Context, id: Long, title: String, stop: String, sound: Boolean, vibrate: Boolean) {
        if (!canNotify(context)) return
        mayShowDone = true
        val channel = "timer_done_" + (if (sound) "s" else "") + (if (vibrate) "v" else "") + "_1"
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(channel, context.getString(R.string.timer_channel_done), NotificationManager.IMPORTANCE_HIGH)
            if (sound) {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ch.setSound(
                    uri,
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
            } else {
                ch.setSound(null, null)
            }
            ch.enableVibration(vibrate)
            if (vibrate) ch.vibrationPattern = VIBRATION
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(ch)
        }
        val stopIntent = PendingIntent.getBroadcast(
            context, 100_000 + id.toInt(), receiverIntent(context, ACTION_STOP, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle(title)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openApp(context))
            .setDeleteIntent(stopIntent)
            .addAction(0, stop, stopIntent)
        if (Build.VERSION.SDK_INT < 26) {
            if (vibrate) builder.setVibrate(VIBRATION)
            if (sound) builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
        }
        val notification = builder.build()
        // Keep ringing / vibrating until it's stopped, like an alarm clock.
        notification.flags = notification.flags or android.app.Notification.FLAG_INSISTENT
        runCatching { NotificationManagerCompat.from(context).notify(DONE_BASE + id.toInt(), notification) }
    }

    fun cancelDone(context: Context, id: Long) =
        NotificationManagerCompat.from(context).cancel(DONE_BASE + id.toInt())

    /** The app rings itself now, so the "done" notifications can go. */
    fun cancelAllDone(context: Context) {
        if (!mayShowDone) return
        mayShowDone = false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            manager.activeNotifications.filter { it.id >= DONE_BASE }.forEach { manager.cancel(it.id) }
        }
    }
}
