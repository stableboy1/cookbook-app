package io.github.stableboy1.cookbook.ui.settings

import io.github.stableboy1.cookbook.resources.backup_send
import io.github.stableboy1.cookbook.resources.backup_restore
import io.github.stableboy1.cookbook.resources.backup_make
import io.github.stableboy1.cookbook.resources.backup_last_weeks
import io.github.stableboy1.cookbook.resources.backup_last_days
import io.github.stableboy1.cookbook.resources.backup_last_today
import io.github.stableboy1.cookbook.resources.backup_none_yet
import io.github.stableboy1.cookbook.resources.backup_recipes_here
import io.github.stableboy1.cookbook.resources.settings_bring_in_hint
import io.github.stableboy1.cookbook.resources.settings_bring_in
import io.github.stableboy1.cookbook.resources.settings_units_hint
import io.github.stableboy1.cookbook.resources.settings_units
import io.github.stableboy1.cookbook.resources.settings_timer_screen_hint
import io.github.stableboy1.cookbook.resources.settings_timer_screen
import io.github.stableboy1.cookbook.resources.settings_cook_recipes
import io.github.stableboy1.cookbook.resources.settings_notifications
import io.github.stableboy1.cookbook.resources.settings_text_size
import io.github.stableboy1.cookbook.resources.settings_look
import io.github.stableboy1.cookbook.resources.settings_you
import org.jetbrains.compose.resources.pluralStringResource
import kotlin.time.Instant
import kotlin.time.Clock
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.TimeZone
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.isUnspecified
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.background
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.FormatSize
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.foundation.layout.ColumnScope
import io.github.stableboy1.cookbook.platform.PushException
import io.github.stableboy1.cookbook.platform.PushProblem
import io.github.stableboy1.cookbook.social.PushNotifications
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.social.SocialProblem
import io.github.stableboy1.cookbook.resources.push_blocked
import io.github.stableboy1.cookbook.resources.push_failed
import io.github.stableboy1.cookbook.resources.push_home_screen
import io.github.stableboy1.cookbook.resources.push_on
import io.github.stableboy1.cookbook.resources.push_sign_in
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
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
import io.github.stableboy1.cookbook.resources.friends_row
import io.github.stableboy1.cookbook.resources.import_done
import io.github.stableboy1.cookbook.resources.import_done_skipped
import io.github.stableboy1.cookbook.resources.import_failed
import io.github.stableboy1.cookbook.resources.keep_screen_on
import io.github.stableboy1.cookbook.resources.keep_screen_on_hint
import io.github.stableboy1.cookbook.resources.language_dutch
import io.github.stableboy1.cookbook.resources.language_english
import io.github.stableboy1.cookbook.resources.menu_manage_tags
import io.github.stableboy1.cookbook.resources.settings_language
import io.github.stableboy1.cookbook.resources.settings_title
import io.github.stableboy1.cookbook.resources.report_row
import io.github.stableboy1.cookbook.resources.report_list_row
import io.github.stableboy1.cookbook.resources.report_list_row_hint
import androidx.compose.material.icons.outlined.Inbox
import io.github.stableboy1.cookbook.resources.share_chooser_backup
import io.github.stableboy1.cookbook.resources.shopping_metric
import io.github.stableboy1.cookbook.resources.shopping_metric_hint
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
    onPage: (SettingsPage) -> Unit = {},
) {
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val textSize by viewModel.recipeTextSize.collectAsStateWithLifecycle()
    val recipeCount by viewModel.recipeCount.collectAsStateWithLifecycle()
    val lastBackup by viewModel.lastBackup.collectAsStateWithLifecycle()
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
    val backupSubject = stringResource(Res.string.backup_share_subject)
    val backupChooser = stringResource(Res.string.share_chooser_backup)

    SettingsFrame(stringResource(Res.string.settings_title), onBack, snackbar) {
        BackupCard(
            recipes = recipeCount,
            lastBackup = lastBackup,
            onBackup = backupLauncher::exportRecipes,
            onRestore = backupLauncher::importRecipes,
            onSend = {
                backupLauncher.shareBackup(
                    subject = backupSubject,
                    body = { count -> getString(Res.string.backup_share_body, count) },
                    chooserTitle = backupChooser,
                )
            },
        )

        SectionTitle(stringResource(Res.string.settings_you))
        SettingsCard {
            LinkRow(Icons.Outlined.People, Res.string.friends_row, null, onFriends)
            if (push != null) PushRow(push, snackbar)
            RowDivider()
            ChoiceRow(
                Icons.Outlined.Palette, Res.string.settings_look,
                listOf(
                    Choice(ThemeMode.LIGHT, Res.string.theme_light),
                    Choice(ThemeMode.DARK, Res.string.theme_dark),
                    Choice(ThemeMode.SYSTEM, Res.string.theme_system),
                ),
                selected = themeMode,
                onSelect = viewModel::setThemeMode,
            )
            RowDivider()
            ChoiceRow(
                Icons.Outlined.FormatSize, Res.string.settings_text_size,
                listOf(
                    Choice("small", Res.string.text_size_small, letter = 14.sp),
                    Choice("normal", Res.string.text_size_normal, letter = 18.sp),
                    Choice("large", Res.string.text_size_large, letter = 24.sp),
                ),
                selected = textSize,
                onSelect = viewModel::setRecipeTextSize,
            )
            RowDivider()
            ChoiceRow(
                Icons.Outlined.Translate, Res.string.settings_language,
                listOf(
                    Choice(AppLanguage.ENGLISH, Res.string.language_english),
                    Choice(AppLanguage.DUTCH, Res.string.language_dutch),
                ),
                selected = language,
                onSelect = viewModel::setLanguage,
            )
        }

        SectionTitle(stringResource(Res.string.settings_cook_recipes))
        SettingsCard {
            LinkRow(Icons.Outlined.Timer, Res.string.settings_timer_screen, Res.string.settings_timer_screen_hint) { onPage(SettingsPage.TIMER) }
            RowDivider()
            LinkRow(Icons.Outlined.Straighten, Res.string.settings_units, Res.string.settings_units_hint) { onPage(SettingsPage.UNITS) }
            RowDivider()
            LinkRow(Icons.Outlined.Sell, Res.string.menu_manage_tags, null, onManageTags)
            RowDivider()
            LinkRow(Icons.Outlined.Download, Res.string.settings_bring_in, Res.string.settings_bring_in_hint) { onPage(SettingsPage.BRING_IN) }
        }

        val report = io.github.stableboy1.cookbook.ui.report.LocalReportProblem.current
        val isAdmin by (social?.isAdmin ?: kotlinx.coroutines.flow.MutableStateFlow(false)).collectAsStateWithLifecycle()
        LaunchedEffect(social) { social?.let { runCatching { it.refreshAdmin() } } }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) {
            CardButton(Res.string.report_row, Modifier.weight(1f)) { report(null) }
            CardButton(Res.string.welcome_row, Modifier.weight(1f), onWelcome)
        }
        if (isAdmin) {
            Spacer(Modifier.height(10.dp))
            SettingsCard { LinkRow(Icons.Outlined.Inbox, Res.string.report_list_row, Res.string.report_list_row_hint, onReports) }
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

/** The settings that take a page of their own. */
enum class SettingsPage(val title: StringResource) {
    TIMER(Res.string.settings_timer_screen),
    UNITS(Res.string.settings_units),
    BRING_IN(Res.string.settings_bring_in),
}

@Composable
fun SettingsPageScreen(page: SettingsPage, viewModel: SettingsViewModel, backup: BackupService, onBack: () -> Unit, onVideo: (String) -> Unit) {
    SettingsFrame(stringResource(page.title), onBack) {
        Spacer(Modifier.height(8.dp))
        SettingsCard {
            when (page) {
                SettingsPage.TIMER -> {
                    val sound by viewModel.timerSound.collectAsStateWithLifecycle()
                    val vibrate by viewModel.timerVibrate.collectAsStateWithLifecycle()
                    val keepScreenOn by viewModel.keepScreenOn.collectAsStateWithLifecycle()
                    Setting(Icons.Outlined.Alarm, Res.string.timer_sound, Res.string.timer_sound_hint, sound, viewModel::setTimerSound)
                    RowDivider()
                    Setting(Icons.Outlined.Vibration, Res.string.timer_vibrate, Res.string.timer_vibrate_hint, vibrate, viewModel::setTimerVibrate)
                    RowDivider()
                    Setting(Icons.Outlined.Lightbulb, Res.string.keep_screen_on, Res.string.keep_screen_on_hint, keepScreenOn, viewModel::setKeepScreenOn)
                }
                SettingsPage.UNITS -> {
                    val metric by viewModel.shoppingMetric.collectAsStateWithLifecycle()
                    var converter by rememberSaveable { mutableStateOf(false) }
                    if (converter) ConverterSheet(onDismiss = { converter = false })
                    Setting(Icons.Outlined.Straighten, Res.string.shopping_metric, Res.string.shopping_metric_hint, metric, viewModel::setShoppingMetric)
                    RowDivider()
                    LinkRow(Icons.Outlined.Calculate, Res.string.converter_title, Res.string.converter_hint) { converter = true }
                }
                SettingsPage.BRING_IN -> {
                    val webImport = rememberWebImport(backup, onVideo)
                    LinkRow(Icons.Outlined.Link, Res.string.web_import_link_title, Res.string.web_import_link_row_hint) { webImport.askLink() }
                    RowDivider()
                    LinkRow(Icons.Outlined.Description, Res.string.web_import_files, Res.string.web_import_files_hint, webImport::chooseFiles)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsFrame(
    title: String,
    onBack: () -> Unit,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().readableWidth().verticalScroll(rememberScrollState()).navigationBarsPadding(),
            content = content,
        )
    }
}

/** On top, because nothing else in Settings matters as much: how many recipes, and when they were last safe. */
@Composable
private fun BackupCard(recipes: Int?, lastBackup: Long?, onBackup: () -> Unit, onRestore: () -> Unit, onSend: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(28.dp))
                Column {
                    val count = recipes ?: 0
                    Text(pluralStringResource(Res.plurals.backup_recipes_here, count, count), style = MaterialTheme.typography.titleMedium)
                    if (count > 0 || lastBackup != null) Text(lastBackupLabel(lastBackup), style = MaterialTheme.typography.bodyMedium)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 14.dp),
            ) {
                Button(onClick = onBackup, shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(8.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text(stringResource(Res.string.backup_make), textAlign = TextAlign.Center)
                }
                OutlinedButton(
                    onClick = onRestore,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        contentColor = LocalAccent.current,
                    ),
                    border = null,
                    contentPadding = PaddingValues(8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(Res.string.backup_restore), textAlign = TextAlign.Center)
                }
            }
            TextButton(onClick = onSend, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.backup_send), color = MaterialTheme.colorScheme.onPrimaryContainer, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun lastBackupLabel(millis: Long?): String {
    if (millis == null) return stringResource(Res.string.backup_none_yet)
    val zone = TimeZone.currentSystemDefault()
    val then = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone).date.toEpochDays()
    val days = (Clock.System.now().toLocalDateTime(zone).date.toEpochDays() - then).toInt()
    return when {
        days <= 0 -> stringResource(Res.string.backup_last_today)
        days < 14 -> pluralStringResource(Res.plurals.backup_last_days, days, days)
        else -> pluralStringResource(Res.plurals.backup_last_weeks, days / 7, days / 7)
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

/** [letter]: shown as an "A" of that size instead of the word. */
private data class Choice<T>(val value: T, val label: StringResource, val letter: TextUnit = TextUnit.Unspecified)

/** A setting with its few choices next to its name: one tap, no list to open. Wraps when it doesn't fit. */
@Composable
private fun <T> ChoiceRow(icon: ImageVector, title: StringResource, options: List<Choice<T>>, selected: T?, onSelect: (T) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(icon, contentDescription = null, tint = LocalAccent.current)
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 8.dp))
        }
        Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer) {
            Row(Modifier.selectableGroup().padding(3.dp)) {
                options.forEach { option ->
                    val on = option.value == selected
                    val background by animateColorAsState(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                    val label = stringResource(option.label)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.height(44.dp).widthIn(min = 44.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(background)
                            .selectable(selected = on, role = Role.RadioButton) { onSelect(option.value) }
                            .padding(horizontal = 9.dp),
                    ) {
                        val word = option.letter.isUnspecified
                        Text(
                            if (word) label else "A",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = if (word) TextUnit.Unspecified else option.letter,
                            color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = if (word) Modifier else Modifier.semantics { contentDescription = label },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Setting(icon: ImageVector, title: StringResource, hint: StringResource, on: Boolean?, onChange: (Boolean) -> Unit) {
    if (on != null) SwitchRow(stringResource(title), stringResource(hint), on, onChange, icon, sidePadding = 16.dp)
}

@Composable
private fun CardButton(label: StringResource, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, shape = MaterialTheme.shapes.large, contentPadding = PaddingValues(horizontal = 8.dp), modifier = modifier.heightIn(min = 52.dp)) {
        Text(stringResource(label), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun LinkRow(icon: ImageVector, title: StringResource, subtitle: StringResource?, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Icon(icon, contentDescription = null, tint = LocalAccent.current)
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) Text(
                stringResource(subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
    }
}

/** The one look for every group of settings. */
@Composable
private fun SettingsCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
    ) {
        Column(modifier, content = content)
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
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        )
        return
    }
    SwitchRow(
        title = stringResource(Res.string.settings_notifications),
        subtitle = null,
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
        icon = Icons.Outlined.Notifications,
        sidePadding = 16.dp,
    )
}
