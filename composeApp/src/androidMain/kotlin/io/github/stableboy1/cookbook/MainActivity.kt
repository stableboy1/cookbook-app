package io.github.stableboy1.cookbook

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.stableboy1.cookbook.platform.AndroidTimerAlarm
import io.github.stableboy1.cookbook.timer.AppVisibility

class MainActivity : ComponentActivity() {
    /** A recipe file opened from another app (WhatsApp, mail, Files), until it's handled. */
    private var incomingFile by mutableStateOf<String?>(null)

    /** Text shared to the app, e.g. a recipe page shared from Chrome. */
    private var incomingText by mutableStateOf<String?>(null)

    /** Asked once, the first time a kitchen timer starts (Android 13+). */
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private fun askNotificationPermissionOnce() {
        if (android.os.Build.VERSION.SDK_INT < 33) return
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) return
        val prefs = getSharedPreferences("timer", Context.MODE_PRIVATE)
        if (prefs.getBoolean("asked_notifications", false)) return
        prefs.edit().putBoolean("asked_notifications", true).apply()
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.visible = true
        val container = (application as CookbookApplication).container
        (container.alarm as? AndroidTimerAlarm)?.askNotificationPermission = ::askNotificationPermissionOnce
        // Back on screen: catch up, and ring in the app instead of the notification.
        container.timers.refresh()
    }

    override fun onStop() {
        AppVisibility.visible = false
        val container = (application as CookbookApplication).container
        (container.alarm as? AndroidTimerAlarm)?.askNotificationPermission = null
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Light (cream) app by default: dark status/navigation bar icons.
        applySystemBars(dark = false)
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            incomingFile = intent.openedFile()
            incomingText = intent.sharedText()
        }
        val container = (application as CookbookApplication).container
        setContent {
            App(
                container,
                onDarkTheme = ::applySystemBars,
                incomingFile = incomingFile,
                onIncomingFileHandled = { incomingFile = null },
                incomingText = incomingText,
                onIncomingTextHandled = { incomingText = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.openedFile()?.let { incomingFile = it }
        intent.sharedText()?.let { incomingText = it }
    }

    private fun Intent.openedFile(): String? =
        if (action == Intent.ACTION_VIEW) data?.toString() else null

    private fun Intent.sharedText(): String? =
        if (action == Intent.ACTION_SEND && type == "text/plain") getStringExtra(Intent.EXTRA_TEXT) else null

    private fun applySystemBars(dark: Boolean) {
        val style = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
