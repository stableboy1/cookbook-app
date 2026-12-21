package io.github.stableboy1.cookbook.ui.settings

import io.github.stableboy1.cookbook.platform.PushException
import io.github.stableboy1.cookbook.platform.PushProblem
import io.github.stableboy1.cookbook.social.PushNotifications
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.social.SocialProblem
import io.github.stableboy1.cookbook.resources.push_blocked
import io.github.stableboy1.cookbook.resources.push_failed
import io.github.stableboy1.cookbook.resources.push_hint
import io.github.stableboy1.cookbook.resources.push_home_screen
import io.github.stableboy1.cookbook.resources.push_on
import io.github.stableboy1.cookbook.resources.push_sign_in
import io.github.stableboy1.cookbook.resources.push_title
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.WavingHand
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.data.AppLanguage
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.ThemeMode
import io.github.stableboy1.cookbook.platform.BackupResult
import io.github.stableboy1.cookbook.platform.isWebApp
import io.github.stableboy1.cookbook.platform.rememberAppVersion
import io.github.stableboy1.cookbook.platform.rememberBackupLauncher
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.app_version
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.backup_share_body
import io.github.stableboy1.cookbook.resources.backup_share_subject
import io.github.stableboy1.cookbook.resources.converter_hint
import io.github.stableboy1.cookbook.resources.converter_title
import io.github.stableboy1.cookbook.resources.export_done
import io.github.stableboy1.cookbook.resources.export_failed
import io.github.stableboy1.cookbook.resources.export_hint
import io.github.stableboy1.cookbook.resources.friends_row
import io.github.stableboy1.cookbook.resources.friends_row_hint
import io.github.stableboy1.cookbook.resources.import_done
import io.github.stableboy1.cookbook.resources.import_done_skipped
import io.github.stableboy1.cookbook.resources.import_failed
import io.github.stableboy1.cookbook.resources.import_hint
import io.github.stableboy1.cookbook.resources.keep_screen_on
import io.github.stableboy1.cookbook.resources.keep_screen_on_hint
import io.github.stableboy1.cookbook.resources.language_dutch
import io.github.stableboy1.cookbook.resources.language_english
import io.github.stableboy1.cookbook.resources.manage_tags_hint
import io.github.stableboy1.cookbook.resources.menu_export
import io.github.stableboy1.cookbook.resources.menu_import
import io.github.stableboy1.cookbook.resources.menu_manage_tags
import io.github.stableboy1.cookbook.resources.settings_appearance
import io.github.stableboy1.cookbook.resources.settings_appearance_hint
import io.github.stableboy1.cookbook.resources.settings_cooking
import io.github.stableboy1.cookbook.resources.settings_friends
import io.github.stableboy1.cookbook.resources.settings_language
import io.github.stableboy1.cookbook.resources.settings_recipes
import io.github.stableboy1.cookbook.resources.settings_title
import io.github.stableboy1.cookbook.resources.settings_help
import io.github.stableboy1.cookbook.resources.report_row
import io.github.stableboy1.cookbook.resources.report_row_hint
import io.github.stableboy1.cookbook.resources.report_list_row
import io.github.stableboy1.cookbook.resources.report_list_row_hint
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Inbox
import io.github.stableboy1.cookbook.resources.share_backup
import io.github.stableboy1.cookbook.resources.share_backup_hint
import io.github.stableboy1.cookbook.resources.share_chooser_backup
import io.github.stableboy1.cookbook.resources.shopping_metric
import io.github.stableboy1.cookbook.resources.shopping_metric_hint
import io.github.stableboy1.cookbook.resources.text_size_hint
import io.github.stableboy1.cookbook.resources.text_size_large
import io.github.stableboy1.cookbook.resources.text_size_normal
import io.github.stableboy1.cookbook.resources.text_size_small
import io.github.stableboy1.cookbook.resources.theme_dark
import io.github.stableboy1.cookbook.resources.theme_light
import io.github.stableboy1.cookbook.resources.theme_system
import io.github.stableboy1.cookbook.resources.timer_sound
import io.github.stableboy1.cookbook.resources.timer_sound_hint
import io.github.stableboy1.cookbook.resources.timer_vibrate
import io.github.stableboy1.cookbook.resources.timer_vibrate_hint
import io.github.stableboy1.cookbook.resources.update_available
import io.github.stableboy1.cookbook.resources.update_available_body
import io.github.stableboy1.cookbook.resources.update_check
import io.github.stableboy1.cookbook.resources.update_checking
import io.github.stableboy1.cookbook.resources.update_download
import io.github.stableboy1.cookbook.resources.update_failed
import io.github.stableboy1.cookbook.resources.update_later
import io.github.stableboy1.cookbook.resources.update_latest
import io.github.stableboy1.cookbook.resources.web_import_files
import io.github.stableboy1.cookbook.resources.web_import_files_hint
import io.github.stableboy1.cookbook.resources.web_import_link_row_hint
import io.github.stableboy1.cookbook.resources.web_import_link_title
import io.github.stableboy1.cookbook.resources.web_updates_hint
import io.github.stableboy1.cookbook.resources.welcome_row
import io.github.stableboy1.cookbook.resources.welcome_row_hint
import io.github.stableboy1.cookbook.social.UpdateCheck
import io.github.stableboy1.cookbook.ui.components.ConverterSheet
import io.github.stableboy1.cookbook.ui.components.SwitchRow
import io.github.stableboy1.cookbook.ui.components.readableWidth
import io.github.stableboy1.cookbook.ui.importer.rememberWebImport
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    backup: BackupService,
    onBack: () -> Unit,
    onManageTags: () -> Unit,
    onFriends: () -> Unit,
    onWelcome: () -> Unit = {},
    push: PushNotifications? = null,
    social: io.github.stableboy1.cookbook.social.SocialService? = null,
    onReports: () -> Unit = {},
    onVideo: (String) -> Unit = {},
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val keepScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val backupLauncher = rememberBackupLauncher(backup) { result ->
        scope.launch {
            val message = when (result) {
                is BackupResult.Exported -> getPluralString(Res.plurals.export_done, result.count, result.count)
                is BackupResult.Imported ->
                    if (result.skipped == 0) {
                        getPluralString(Res.plurals.import_done, result.imported, result.imported)
                    } else {
                        getString(Res.string.import_done_skipped, result.imported, result.skipped)
                    }
                BackupResult.ExportFailed -> getString(Res.string.export_failed)
                BackupResult.ImportFailed -> getString(Res.string.import_failed)
            }
            snackbar.showSnackbar(message)
        }
    }
    val webImport = rememberWebImport(backup, onVideo)
    val backupSubject = stringResource(Res.string.backup_share_subject)
    val backupChooser = stringResource(Res.string.share_chooser_backup)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().readableWidth().verticalScroll(rememberScrollState()).navigationBarsPadding(),
        ) {
            SectionTitle(stringResource(Res.string.settings_friends))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            ) {
                Column {
                    LinkRow(Icons.Filled.People, Res.string.friends_row, Res.string.friends_row_hint, onFriends)
                    if (push != null) PushRow(push, snackbar)
                }
            }

            SectionTitle(stringResource(Res.string.settings_appearance))
            Hint(stringResource(Res.string.settings_appearance_hint))
            ChoiceChips(
                options = listOf(
                    Choice(ThemeMode.LIGHT, Res.string.theme_light, Icons.Filled.LightMode),
                    Choice(ThemeMode.DARK, Res.string.theme_dark, Icons.Filled.DarkMode),
                    Choice(ThemeMode.SYSTEM, Res.string.theme_system, Icons.Filled.Smartphone),
                ),
                selected = themeMode,
                onSelect = viewModel::setThemeMode,
            )
            val textSize by viewModel.recipeTextSize.collectAsStateWithLifecycle()
            Hint(stringResource(Res.string.text_size_hint))
            ChoiceChips(
                options = listOf(
                    Choice("small", Res.string.text_size_small, null),
                    Choice("normal", Res.string.text_size_normal, null),
                    Choice("large", Res.string.text_size_large, null),
                ),
                selected = textSize,
                onSelect = viewModel::setRecipeTextSize,
            )

            SectionTitle(stringResource(Res.string.settings_cooking))
            keepScreenOn?.let { on ->
                SwitchRow(
                    title = stringResource(Res.string.keep_screen_on),
                    subtitle = stringResource(Res.string.keep_screen_on_hint),
                    checked = on,
                    onCheckedChange = viewModel::setKeepScreenOn,
                    icon = Icons.Filled.Lightbulb,
                )
            }
            val timerVibrate by viewModel.timerVibrate.collectAsStateWithLifecycle()
            val timerSound by viewModel.timerSound.collectAsStateWithLifecycle()
            timerVibrate?.let { on ->
                SwitchRow(
                    title = stringResource(Res.string.timer_vibrate),
                    subtitle = stringResource(Res.string.timer_vibrate_hint),
                    checked = on,
                    onCheckedChange = viewModel::setTimerVibrate,
                    icon = Icons.Filled.Vibration,
                )
            }
            var converter by rememberSaveable { mutableStateOf(false) }
            LinkRow(Icons.Filled.Calculate, Res.string.converter_title, Res.string.converter_hint) { converter = true }
            if (converter) ConverterSheet(onDismiss = { converter = false })
            val shoppingMetric by viewModel.shoppingMetric.collectAsStateWithLifecycle()
            shoppingMetric?.let { on ->
                SwitchRow(
                    title = stringResource(Res.string.shopping_metric),
                    subtitle = stringResource(Res.string.shopping_metric_hint),
                    checked = on,
                    onCheckedChange = viewModel::setShoppingMetric,
                    icon = Icons.Filled.Straighten,
                )
            }
            timerSound?.let { on ->
                SwitchRow(
                    title = stringResource(Res.string.timer_sound),
                    subtitle = stringResource(Res.string.timer_sound_hint),
                    checked = on,
                    onCheckedChange = viewModel::setTimerSound,
                    icon = Icons.Filled.Alarm,
                )
            }

            SectionTitle(stringResource(Res.string.settings_language))
            ChoiceChips(
                options = listOf(
                    Choice(AppLanguage.ENGLISH, Res.string.language_english, null),
                    Choice(AppLanguage.DUTCH, Res.string.language_dutch, null),
                ),
                selected = language,
                onSelect = viewModel::setLanguage,
            )

            SectionTitle(stringResource(Res.string.settings_recipes))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            ) {
                Column {
                    LinkRow(Icons.Filled.WavingHand, Res.string.welcome_row, Res.string.welcome_row_hint, onWelcome)
                    RowDivider()
                    LinkRow(Icons.Filled.Sell, Res.string.menu_manage_tags, Res.string.manage_tags_hint, onManageTags)
                    RowDivider()
                    LinkRow(Icons.Filled.Upload, Res.string.menu_export, Res.string.export_hint, backupLauncher::exportRecipes)
                    RowDivider()
                    LinkRow(Icons.Filled.MailOutline, Res.string.share_backup, Res.string.share_backup_hint) {
                        backupLauncher.shareBackup(
                            subject = backupSubject,
                            body = { count -> getString(Res.string.backup_share_body, count) },
                            chooserTitle = backupChooser,
                        )
                    }
                    RowDivider()
                    LinkRow(Icons.Filled.Download, Res.string.menu_import, Res.string.import_hint, backupLauncher::importRecipes)
                    RowDivider()
                    LinkRow(Icons.Filled.Link, Res.string.web_import_link_title, Res.string.web_import_link_row_hint) { webImport.askLink() }
                    RowDivider()
                    LinkRow(Icons.Filled.Description, Res.string.web_import_files, Res.string.web_import_files_hint, webImport::chooseFiles)
                }
            }

            SectionTitle(stringResource(Res.string.settings_help))
            val report = io.github.stableboy1.cookbook.ui.report.LocalReportProblem.current
            val isAdmin by (social?.isAdmin ?: kotlinx.coroutines.flow.MutableStateFlow(false)).collectAsStateWithLifecycle()
            LaunchedEffect(social) { social?.let { runCatching { it.refreshAdmin() } } }
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
            ) {
                Column {
                    LinkRow(Icons.Filled.BugReport, Res.string.report_row, Res.string.report_row_hint) { report(null) }
                    if (isAdmin) {
                        RowDivider()
                        LinkRow(Icons.Filled.Inbox, Res.string.report_list_row, Res.string.report_list_row_hint, onReports)
                    }
                }
            }

            val appVersion = rememberAppVersion()
            Text(
                stringResource(Res.string.app_version, appVersion),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            )
            if (!isWebApp) UpdateButton(appVersion, snackbar)
            else Text(
                stringResource(Res.string.web_updates_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** "Check for updates": compares with the newest build on the app's website. */
@Composable
private fun UpdateButton(appVersion: String, snackbar: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    var checking by remember { mutableStateOf(false) }
    var available by remember { mutableStateOf<Int?>(null) }
    val current = UpdateCheck.buildOf(appVersion) ?: 0
    TextButton(
        onClick = {
            checking = true
            scope.launch {
                val latest = UpdateCheck.latestBuild()
                checking = false
                when {
                    latest == null -> snackbar.showSnackbar(getString(Res.string.update_failed))
                    latest > current -> available = latest
                    else -> snackbar.showSnackbar(getString(Res.string.update_latest))
                }
            }
        },
        enabled = !checking,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 48.dp),
    ) {
        Text(stringResource(if (checking) Res.string.update_checking else Res.string.update_check))
    }
    available?.let { build ->
        AlertDialog(
            onDismissRequest = { available = null },
            title = { Text(stringResource(Res.string.update_available)) },
            text = { Text(stringResource(Res.string.update_available_body, build, current)) },
            confirmButton = {
                TextButton(onClick = {
                    available = null
                    runCatching { uriHandler.openUri(UpdateCheck.APK) }
                }) { Text(stringResource(Res.string.update_download)) }
            },
            dismissButton = {
                TextButton(onClick = { available = null }) { Text(stringResource(Res.string.update_later)) }
            },
        )
    }
}

private data class Choice<T>(val value: T, val label: StringResource, val icon: ImageVector?)

/** One-of-a-kind choice, in the same big rounded chips as the tags. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceChips(options: List<Choice<T>>, selected: T?, onSelect: (T) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 20.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option.value == selected,
                onClick = { onSelect(option.value) },
                label = { Text(stringResource(option.label), style = MaterialTheme.typography.titleSmall) },
                leadingIcon = option.icon?.let { icon ->
                    { Icon(icon, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                },
                shape = MaterialTheme.shapes.extraLarge,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                    iconColor = LocalAccent.current,
                ),
                modifier = Modifier.height(48.dp),
            )
        }
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: StringResource, subtitle: StringResource, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = LocalAccent.current)
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(horizontal = 16.dp))
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = LocalAccent.current,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 8.dp),
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
    )
}

/** "Notifications on this device": asks permission in the tap, then registers with the server. */
@Composable
private fun PushRow(push: PushNotifications, snackbar: SnackbarHostState) {
    val problem = push.problem
    if (problem == PushProblem.NOT_SUPPORTED) return
    val enabledFlow = remember { push.enabled }
    val enabled by enabledFlow.collectAsState(initial = null)
    val on = enabled ?: return
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    RowDivider()
    if (problem == PushProblem.ADD_TO_HOME_SCREEN) {
        Text(
            stringResource(Res.string.push_home_screen),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        )
        return
    }
    SwitchRow(
        title = stringResource(Res.string.push_title),
        subtitle = stringResource(Res.string.push_hint),
        checked = on,
        onCheckedChange = { want ->
            if (busy) return@SwitchRow
            if (want) push.startPermissionRequest()
            busy = true
            scope.launch {
                val message = try {
                    if (want) {
                        push.turnOn()
                        getString(Res.string.push_on)
                    } else {
                        push.turnOff()
                        null
                    }
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: PushException) {
                    getString(if (e.problem == PushProblem.BLOCKED) Res.string.push_blocked else Res.string.push_failed)
                } catch (e: SocialException) {
                    getString(if (e.problem == SocialProblem.SIGNED_OUT) Res.string.push_sign_in else Res.string.push_failed)
                } finally {
                    busy = false
                }
                message?.let { snackbar.showSnackbar(it) }
            }
        },
        icon = Icons.Filled.Notifications,
    )
}
