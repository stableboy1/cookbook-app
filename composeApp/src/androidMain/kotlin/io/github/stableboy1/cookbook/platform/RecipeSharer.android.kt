package io.github.stableboy1.cookbook.platform

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import io.github.stableboy1.cookbook.data.BackupService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.File

@Composable
actual fun rememberRecipeSharer(backup: BackupService): RecipeSharer {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(context, backup) {
        object : RecipeSharer {
            override fun share(request: ShareRequest, onFailed: () -> Unit) {
                scope.launch {
                    val opened = try {
                        startChooser(context, buildIntent(context, backup, request), request.chooserTitle)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        false
                    }
                    if (opened && (request.photoPath != null || request.includeRecipeFile)) {
                        // Messenger (and sometimes WhatsApp) drop the text when a picture or file
                        // is attached. With the text on the clipboard, it's one paste away.
                        copyToClipboard(context, request.title, request.text)
                    }
                    if (!opened) onFailed()
                }
            }
        }
    }
}

private suspend fun buildIntent(context: Context, backup: BackupService, request: ShareRequest): Intent {
    val attachments = buildList {
        request.photoPath?.let(::File)?.takeIf { it.exists() }?.let { add(shareUri(context, it)) }
        if (request.includeRecipeFile) {
            add(shareUri(context, BackupFiles.exportRecipeToShareFile(context, backup, request.recipeId, request.title)))
        }
    }
    val intent = when (attachments.size) {
        0 -> Intent(Intent.ACTION_SEND).setType("text/plain")
        1 -> Intent(Intent.ACTION_SEND)
            .setType(if (request.includeRecipeFile) "application/zip" else "image/jpeg")
            .putExtra(Intent.EXTRA_STREAM, attachments[0])
        else -> Intent(Intent.ACTION_SEND_MULTIPLE)
            .setType("*/*")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(attachments))
    }
    intent.putExtra(Intent.EXTRA_SUBJECT, request.title)
    intent.putExtra(Intent.EXTRA_TEXT, request.text)
    if (attachments.isNotEmpty()) {
        val clip = ClipData.newRawUri(null, attachments[0])
        attachments.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        intent.clipData = clip
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return intent
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    runCatching { clipboard.setPrimaryClip(ClipData.newPlainText(label, text)) }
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
