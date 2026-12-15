package io.github.stableboy1.cookbook

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    /** A recipe file opened from another app (WhatsApp, mail, Files), until it's handled. */
    private var incomingFile by mutableStateOf<String?>(null)

    /** Text shared to the app, e.g. a recipe page shared from Chrome. */
    private var incomingText by mutableStateOf<String?>(null)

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
