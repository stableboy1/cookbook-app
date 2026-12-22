package io.github.stableboy1.cookbook.ui.report

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.stableboy1.cookbook.platform.PhotoStorage
import io.github.stableboy1.cookbook.platform.deviceDescription
import io.github.stableboy1.cookbook.platform.rememberAppVersion
import io.github.stableboy1.cookbook.platform.rememberPhotoPicker
import io.github.stableboy1.cookbook.platform.resolvePhoto
import io.github.stableboy1.cookbook.platform.shareJpeg
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.photo_error
import io.github.stableboy1.cookbook.resources.report_add_screenshot
import io.github.stableboy1.cookbook.resources.report_action
import io.github.stableboy1.cookbook.resources.report_delete
import io.github.stableboy1.cookbook.resources.report_details
import io.github.stableboy1.cookbook.resources.report_details_hint
import io.github.stableboy1.cookbook.resources.report_done
import io.github.stableboy1.cookbook.resources.report_failed
import io.github.stableboy1.cookbook.resources.report_hint
import io.github.stableboy1.cookbook.resources.report_list_empty
import io.github.stableboy1.cookbook.resources.report_list_title
import io.github.stableboy1.cookbook.resources.report_mark_done
import io.github.stableboy1.cookbook.resources.report_mark_open
import io.github.stableboy1.cookbook.resources.report_placeholder
import io.github.stableboy1.cookbook.resources.report_remove_screenshot
import io.github.stableboy1.cookbook.resources.report_send
import io.github.stableboy1.cookbook.resources.report_show_details
import io.github.stableboy1.cookbook.resources.report_thanks
import io.github.stableboy1.cookbook.resources.report_thanks_body
import io.github.stableboy1.cookbook.resources.report_title
import io.github.stableboy1.cookbook.resources.report_without_account
import io.github.stableboy1.cookbook.social.AppLog
import io.github.stableboy1.cookbook.social.ProblemReport
import io.github.stableboy1.cookbook.social.SocialService
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import io.github.stableboy1.cookbook.ui.components.readableWidth
import io.github.stableboy1.cookbook.ui.social.timeAgo
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Opens "Report a problem" from anywhere. The text (e.g. the error a message showed) is added
 * to the report's details.
 */
val LocalReportProblem = compositionLocalOf<(String?) -> Unit> { {} }

/**
 * An error message with a "Report" button that opens "Report a problem" with the error filled in.
 */
suspend fun SnackbarHostState.showError(message: String, report: (String?) -> Unit) {
    AppLog.add("shown: ${message.replace('\n', ' ')}")
    val result = showSnackbar(message, actionLabel = getString(Res.string.report_action), duration = SnackbarDuration.Long)
    if (result == SnackbarResult.ActionPerformed) report(message)
}

/**
 * "Report a problem": a short text, an optional screenshot and (switchable) app details.
 * Works with or without an account. [error] is the message that led here, if any;
 * [screen] the page it was opened from.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportProblemSheet(
    social: SocialService,
    photoStorage: PhotoStorage,
    error: String?,
    screen: String,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val appVersion = rememberAppVersion()
    var text by rememberSaveable { mutableStateOf("") }
    var includeDetails by rememberSaveable { mutableStateOf(true) }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var screenshot by rememberSaveable { mutableStateOf<String?>(null) }
    var sending by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf<String?>(null) }
    val photoError = stringResource(Res.string.photo_error)
    val picker = rememberPhotoPicker(
        onPhoto = { path -> screenshot?.let { old -> scope.launch { photoStorage.delete(old) } }; screenshot = path },
        onError = { failed = photoError },
    )
    val signedIn = social.account.value is io.github.stableboy1.cookbook.social.Account.SignedIn
    val details = remember(error, screen, appVersion) {
        buildString {
            appendLine("Version: $appVersion")
            appendLine("Device: ${deviceDescription()}")
            appendLine("Screen: $screen")
            if (error != null) appendLine("Error shown: ${error.replace('\n', ' ')}")
            val log = AppLog.recent()
            if (log.isNotEmpty()) {
                appendLine("Recent problems:")
                log.takeLast(15).forEach { appendLine("- $it") }
            }
        }.trim()
    }
    val close = {
        screenshot?.let { path -> scope.launch { runCatching { photoStorage.delete(path) } } }
        onDismiss()
    }

    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (sent) {
                Column(Modifier.fillMaxWidth().padding(vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(Res.string.report_thanks), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(Res.string.report_thanks_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(onClick = onDismiss) { Text(stringResource(Res.string.report_done)) }
                }
                return@Column
            }
            Text(stringResource(Res.string.report_title), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(Res.string.report_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(4000) },
                placeholder = { Text(stringResource(Res.string.report_placeholder)) },
                minLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            val shot = screenshot
            if (shot == null) {
                OutlinedButton(onClick = picker::pickFromGallery) {
                    Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(Res.string.report_add_screenshot))
                }
            } else {
                Box {
                    AsyncImage(
                        model = photoStorage.resolvePhoto(shot),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(120.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    IconButton(
                        onClick = { scope.launch { photoStorage.delete(shot) }; screenshot = null },
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.report_remove_screenshot), modifier = Modifier.padding(4.dp))
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.report_details), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(Res.string.report_details_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = includeDetails, onCheckedChange = { includeDetails = it })
            }
            if (includeDetails) {
                TextButton(onClick = { showDetails = !showDetails }) {
                    Icon(if (showDetails) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, contentDescription = null)
                    Text(stringResource(Res.string.report_show_details))
                }
                AnimatedVisibility(showDetails) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            details,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
            if (!signedIn) {
                Text(
                    stringResource(Res.string.report_without_account),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            failed?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
            Button(
                onClick = {
                    sending = true
                    failed = null
                    scope.launch {
                        try {
                            val jpeg = screenshot?.let { shareJpeg(it) }
                            social.sendProblemReport(
                                message = text,
                                details = if (includeDetails) details else null,
                                screenshotJpeg = jpeg,
                                appVersion = appVersion,
                                platform = if (includeDetails) deviceDescription() else "",
                            )
                            screenshot?.let { runCatching { photoStorage.delete(it) } }
                            screenshot = null
                            sent = true
                        } catch (e: kotlinx.coroutines.CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            failed = getString(Res.string.report_failed)
                        } finally {
                            sending = false
                        }
                    }
                },
                enabled = text.isNotBlank() && !sending,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            ) {
                if (sending) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text(stringResource(Res.string.report_send))
            }
        }
    }
}

/** The admin's list of reports: newest first, open ones on top, with a Done mark. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
fun ReportsScreen(social: SocialService, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var reports by remember { mutableStateOf<List<ProblemReport>?>(null) }
    var failed by remember { mutableStateOf(false) }
    suspend fun load() {
        failed = false
        reports = runCatching { social.problemReports() }.onFailure { failed = true }.getOrNull() ?: reports
    }
    LaunchedEffect(Unit) { load() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.report_list_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        val list = reports
        when {
            list == null && !failed -> Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            list.isNullOrEmpty() -> Box(Modifier.padding(padding).fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    stringResource(if (failed) Res.string.report_failed else Res.string.report_list_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            else -> LazyColumn(
                Modifier.padding(padding).fillMaxSize().readableWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(list.sortedBy { it.done }, key = { it.id }) { r ->
                    var open by remember { mutableStateOf(false) }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxWidth().clickable { open = !open },
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            val millis = runCatching { Instant.parse(r.createdAt).toEpochMilliseconds() }.getOrDefault(0L)
                            Text(
                                listOfNotNull(r.reporter?.let { "${it.name} (@${it.username})" }, timeAgo(millis), r.appVersion).joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                r.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (r.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = if (open) Int.MAX_VALUE else 3,
                            )
                            r.screenshotUrl?.let { url ->
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = if (open) ContentScale.FillWidth else ContentScale.Crop,
                                    modifier = (if (open) Modifier.fillMaxWidth() else Modifier.size(96.dp)).clip(RoundedCornerShape(12.dp)),
                                )
                            }
                            if (open) {
                                listOfNotNull(r.platform?.takeIf { it.isNotBlank() }, r.details).forEach {
                                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                        Text(
                                            it,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = {
                                    scope.launch { runCatching { social.setProblemReportDone(r.id, !r.done) }; load() }
                                }) {
                                    Icon(
                                        if (r.done) Icons.Outlined.RadioButtonUnchecked else Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text(stringResource(if (r.done) Res.string.report_mark_open else Res.string.report_mark_done))
                                }
                                if (open) {
                                    TextButton(onClick = { scope.launch { runCatching { social.deleteProblemReport(r) }; load() } }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                                        Spacer(Modifier.size(6.dp))
                                        Text(stringResource(Res.string.report_delete))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
