package io.github.stableboy1.cookbook.platform

import android.content.Context
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import io.github.stableboy1.cookbook.timer.AppVisibility
import io.github.stableboy1.cookbook.timer.KitchenTimer
import io.github.stableboy1.cookbook.timer.TimerNotifications

/** The phone's alarm sound (looping) and/or a repeating vibration, as chosen in Settings. */
class AndroidTimerAlarm(private val context: Context) : TimerAlarm {
    private var ringtone: Ringtone? = null
    private var vibrating = false

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    /** Asks for the notification permission (set by MainActivity; Android 13+). */
    var askNotificationPermission: (() -> Unit)? = null

    override fun schedule(timers: List<KitchenTimer>, sound: Boolean, vibrate: Boolean, texts: TimerTexts) {
        if (timers.any { it.running }) askNotificationPermission?.invoke()
        runCatching { TimerNotifications.schedule(context, timers, sound, vibrate, texts) }
    }

    override fun start(sound: Boolean, vibrate: Boolean) {
        // Off screen, the timer's notification rings instead (see TimerReceiver).
        if (!AppVisibility.visible) return
        TimerNotifications.cancelAllDone(context)
        if (ringtone?.isPlaying == true || vibrating) return
        if (sound) runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(context, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= 28) isLooping = true
                play()
            }
        }
        if (vibrate) runCatching {
            vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
            vibrating = true
        }
    }

    override fun stop() {
        TimerNotifications.cancelAllDone(context)
        runCatching { ringtone?.stop() }
        ringtone = null
        if (vibrating) runCatching { vibrator?.cancel() }
        vibrating = false
    }
}
