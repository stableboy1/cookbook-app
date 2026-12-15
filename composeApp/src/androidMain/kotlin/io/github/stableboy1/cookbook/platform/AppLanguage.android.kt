package io.github.stableboy1.cookbook.platform

import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable
actual fun ProvideAppLanguage(languageCode: String, content: @Composable () -> Unit) {
    val base = LocalConfiguration.current
    val locale = remember(languageCode) { Locale.forLanguageTag(languageCode) }
    // Compose resources read the default locale; a new configuration makes every text recompose.
    Locale.setDefault(locale)
    val configuration = remember(base, locale) { Configuration(base).apply { setLocale(locale) } }
    CompositionLocalProvider(LocalConfiguration provides configuration, content = content)
}

@Composable
actual fun rememberAppVersion(): String {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val info = if (Build.VERSION.SDK_INT >= 33) {
                context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName.orEmpty()
        }.getOrDefault("")
    }
}
