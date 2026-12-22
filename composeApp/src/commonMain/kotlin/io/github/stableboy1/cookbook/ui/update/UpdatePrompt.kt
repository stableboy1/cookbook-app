package io.github.stableboy1.cookbook.ui.update

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.platform.rememberAppVersion
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.update_available
import io.github.stableboy1.cookbook.resources.update_available_body
import io.github.stableboy1.cookbook.resources.update_download
import io.github.stableboy1.cookbook.resources.update_later
import io.github.stableboy1.cookbook.social.UpdateCheck
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** "Later" keeps the pop-up away this long for the same build. */
private const val SNOOZE_MILLIS = 2L * 24 * 60 * 60 * 1000

/**
 * Android: once per start, asks the website for the newest build; when it's newer, a pop-up
 * offers to download it. "Later" hides it for two days (or until an even newer build).
 */
@OptIn(ExperimentalTime::class)
@Composable
fun UpdatePrompt(repository: RecipeRepository) {
    val appVersion = rememberAppVersion()
    val current = UpdateCheck.buildOf(appVersion) ?: return
    var available by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    LaunchedEffect(Unit) {
        val latest = UpdateCheck.latestBuild() ?: return@LaunchedEffect
        if (latest <= current) return@LaunchedEffect
        val (snoozedBuild, snoozedAt) = repository.updateSnooze()
        val now = Clock.System.now().toEpochMilliseconds()
        if (snoozedBuild == latest && now - snoozedAt < SNOOZE_MILLIS) return@LaunchedEffect
        available = latest
    }
    val build = available ?: return
    val later = {
        available = null
        scope.launch { repository.setUpdateSnooze(build, Clock.System.now().toEpochMilliseconds()) }
        Unit
    }
    AlertDialog(
        onDismissRequest = later,
        icon = { Icon(Icons.Outlined.SystemUpdate, contentDescription = null) },
        title = { Text(stringResource(Res.string.update_available)) },
        text = { Text(stringResource(Res.string.update_available_body, build, current)) },
        confirmButton = {
            TextButton(onClick = {
                available = null
                runCatching { uriHandler.openUri(UpdateCheck.APK) }
            }) { Text(stringResource(Res.string.update_download)) }
        },
        dismissButton = { TextButton(onClick = later) { Text(stringResource(Res.string.update_later)) } },
    )
}
