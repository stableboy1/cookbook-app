package io.github.stableboy1.cookbook.platform

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

@Composable
actual fun rememberRecipeSharer(): RecipeSharer {
    val context = LocalContext.current
    return remember(context) {
        object : RecipeSharer {
            override fun share(subject: String, text: String, photoPath: String?, chooserTitle: String): Boolean {
                val photo = photoPath?.let(::File)?.takeIf { it.exists() }
                val uri = photo?.let { runCatching { shareUri(context, it) }.getOrNull() }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, text)
                    if (uri != null) {
                        type = "image/jpeg"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        clipData = ClipData.newRawUri(null, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    } else {
                        type = "text/plain"
                    }
                }
                return startChooser(context, intent, chooserTitle)
            }
        }
    }
}

internal fun shareUri(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

internal fun startChooser(context: Context, intent: Intent, title: String): Boolean = try {
    val chooser = Intent.createChooser(intent, title)
    if (context !is android.app.Activity) chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(chooser)
    true
} catch (e: ActivityNotFoundException) {
    false
}
