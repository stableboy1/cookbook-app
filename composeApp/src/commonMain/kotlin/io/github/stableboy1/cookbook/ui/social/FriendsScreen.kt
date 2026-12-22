package io.github.stableboy1.cookbook.ui.social

import io.github.stableboy1.cookbook.ui.report.showError
import io.github.stableboy1.cookbook.social.UpdateCheck
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import io.github.stableboy1.cookbook.resources.friends_invite_short
import io.github.stableboy1.cookbook.resources.friends_wants
import io.github.stableboy1.cookbook.resources.person_message
import io.github.stableboy1.cookbook.ui.components.readableWidth
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import io.github.stableboy1.cookbook.resources.share_recipes_hint
import io.github.stableboy1.cookbook.resources.share_recipes_title
import io.github.stableboy1.cookbook.ui.components.SwitchRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.platform.ShareRequest
import io.github.stableboy1.cookbook.platform.rememberRecipeSharer
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.friend_accept
import io.github.stableboy1.cookbook.resources.friend_add
import io.github.stableboy1.cookbook.resources.friend_decline
import io.github.stableboy1.cookbook.resources.friend_is_friend
import io.github.stableboy1.cookbook.resources.friend_requested
import io.github.stableboy1.cookbook.resources.friends_empty
import io.github.stableboy1.cookbook.resources.friends_invite
import io.github.stableboy1.cookbook.resources.friends_invite_text
import io.github.stableboy1.cookbook.resources.friends_list
import io.github.stableboy1.cookbook.resources.friends_no_results
import io.github.stableboy1.cookbook.resources.friends_outgoing
import io.github.stableboy1.cookbook.resources.friends_search
import io.github.stableboy1.cookbook.resources.friends_suggested
import io.github.stableboy1.cookbook.resources.friends_suggested_hint
import io.github.stableboy1.cookbook.resources.friends_title
import io.github.stableboy1.cookbook.resources.profile_edit
import io.github.stableboy1.cookbook.resources.profile_finish_hint
import io.github.stableboy1.cookbook.resources.profile_finish_title
import io.github.stableboy1.cookbook.resources.search_clear
import io.github.stableboy1.cookbook.resources.share_chooser
import io.github.stableboy1.cookbook.resources.sign_out
import io.github.stableboy1.cookbook.social.Account
import io.github.stableboy1.cookbook.social.Profile
import io.github.stableboy1.cookbook.ui.components.Avatar
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * Friends: signed out it shows Sign in / Create account; signed in it shows search by username,
 * requests, your friends, people you may know and your own card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    viewModel: SocialViewModel,
    backup: BackupService,
    onBack: () -> Unit,
    onProfile: () -> Unit,
    onOpenFriend: (Profile) -> Unit,
    onMessage: (Profile) -> Unit,
) {
    val account by viewModel.account.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val reportProblem = io.github.stableboy1.cookbook.ui.report.LocalReportProblem.current
    LaunchedEffect(Unit) {
        viewModel.messages.collect { m ->
            val text = getString(m.text) + (m.detail?.let { "\n($it)" } ?: "")
            // An error (it has a technical reason): offer "Report".
            if (m.detail != null) snackbar.showError(text, reportProblem)
            else snackbar.showSnackbar(text)
        }
    }
    LaunchedEffect(account is Account.SignedIn) {
        if (account is Account.SignedIn) viewModel.refresh()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.friends_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    (account as? Account.SignedIn)?.let { InviteButton(it.profile, backup) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize().readableWidth().imePadding()) {
            when (val a = account) {
                Account.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                Account.SignedOut -> SignInForms(viewModel)
                is Account.NeedsProfile -> FinishProfile(viewModel)
                is Account.SignedIn -> Column {
                    if (viewModel.offline) {
                        OfflineBanner(Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp).clickable { viewModel.refresh() })
                    }
                    FriendsContent(viewModel, a.profile, onProfile, onOpenFriend, onMessage)
                }
            }
        }
    }
}

@Composable
private fun FinishProfile(viewModel: SocialViewModel) {
    var username by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf(viewModel.social.suggestedName()) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(Res.string.profile_finish_title), style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
        Text(stringResource(Res.string.profile_finish_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        DisplayNameField(displayName) { displayName = it }
        UsernameField(username, imeAction = ImeAction.Done, onDone = { viewModel.createProfile(username, displayName) }) { username = it }
        BusyButton(Res.string.profile_finish_title, viewModel.busy) { viewModel.createProfile(username, displayName) }
        TextButton(onClick = viewModel::signOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(stringResource(Res.string.sign_out))
        }
    }
}

@Composable
private fun FriendsContent(
    viewModel: SocialViewModel,
    me: Profile,
    onProfile: () -> Unit,
    onOpenFriend: (Profile) -> Unit,
    onMessage: (Profile) -> Unit,
) {
    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp),
    ) {
        // Search by username.
        OutlinedTextField(
            value = viewModel.query,
            onValueChange = viewModel::search,
            placeholder = { Text(stringResource(Res.string.friends_search)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            trailingIcon = if (viewModel.query.isNotEmpty()) {
                {
                    IconButton(onClick = { viewModel.search("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.search_clear))
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
        )
        if (viewModel.query.trim().length >= 2) {
            val problem = viewModel.searchProblem
            if (problem != null) {
                Hint(stringResource(problem))
            } else if (viewModel.results.isEmpty() && !viewModel.searching) {
                Hint(stringResource(Res.string.friends_no_results))
            }
            viewModel.results.forEach { person ->
                val isFriend = friends.friends.any { it.id == person.id }
                val requested = friends.outgoing.any { it.id == person.id }
                PersonRow(person, onClick = { onOpenFriend(person) }) {
                    when {
                        isFriend -> Text(stringResource(Res.string.friend_is_friend), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        requested -> Text(stringResource(Res.string.friend_requested), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        else -> Button(onClick = { viewModel.add(person) }, enabled = !viewModel.busy, shape = MaterialTheme.shapes.large) {
                            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(stringResource(Res.string.friend_add), modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }

        if (friends.incoming.isNotEmpty()) {
            friends.incoming.forEach { person ->
                Column(
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    PersonRow(person, onClick = { onOpenFriend(person) }, subtitle = stringResource(Res.string.friends_wants)) {
                        IconButton(onClick = { viewModel.remove(person) }, enabled = !viewModel.busy) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.friend_decline))
                        }
                    }
                    // Below the name, so both fit on a narrow phone.
                    Button(
                        onClick = { viewModel.accept(person) },
                        enabled = !viewModel.busy,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp).heightIn(min = 48.dp),
                    ) { Text(stringResource(Res.string.friend_accept)) }
                }
            }
        }

        SectionTitle(stringResource(Res.string.friends_list, friends.friends.size))
        if (friends.friends.isEmpty()) {
            Hint(stringResource(Res.string.friends_empty))
        }
        friends.friends.forEach { person ->
            PersonRow(person, onClick = { onOpenFriend(person) }) {
                // Removing a friend is on their page.
                FilledTonalIconButton(
                    onClick = { onMessage(person) },
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = LocalAccent.current,
                    ),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = stringResource(Res.string.person_message), modifier = Modifier.size(22.dp))
                }
            }
        }

        if (friends.suggestions.isNotEmpty()) {
            SectionTitle(stringResource(Res.string.friends_suggested))
            Hint(stringResource(Res.string.friends_suggested_hint))
            friends.suggestions.forEach { person ->
                PersonRow(person, onClick = { onOpenFriend(person) }) {
                    Button(onClick = { viewModel.add(person) }, enabled = !viewModel.busy, shape = MaterialTheme.shapes.large) {
                        Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(stringResource(Res.string.friend_add), modifier = Modifier.padding(start = 6.dp))
                    }
                }
            }
        }

        if (friends.outgoing.isNotEmpty()) {
            SectionTitle(stringResource(Res.string.friends_outgoing))
            friends.outgoing.forEach { person ->
                PersonRow(person) {
                    TextButton(onClick = { viewModel.remove(person) }, enabled = !viewModel.busy) {
                        Text(stringResource(Res.string.cancel))
                    }
                }
            }
        }

        // Your own card, below everyone else.
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp).fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Tap your name to see your page as friends see it.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.clip(MaterialTheme.shapes.medium).clickable { onOpenFriend(me) },
                ) {
                    Avatar(me.name, me.avatarUrl, size = 48.dp)
                    Column(Modifier.weight(1f)) {
                        Text(me.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("@${me.username}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onProfile) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(Res.string.profile_edit), tint = LocalAccent.current)
                    }
                }
                SwitchRow(
                    title = stringResource(Res.string.share_recipes_title),
                    subtitle = stringResource(Res.string.share_recipes_hint),
                    checked = me.shareRecipes,
                    onCheckedChange = viewModel::setShareRecipes,
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                )
            }
        }
    }
}

/** "Invite" in the top bar: sends your username and the download page with any app. */
@Composable
private fun InviteButton(me: Profile, backup: BackupService) {
    val sharer = rememberRecipeSharer(backup)
    val text = stringResource(Res.string.friends_invite_text, me.username, UpdateCheck.SITE)
    val title = stringResource(Res.string.friends_invite)
    val chooser = stringResource(Res.string.share_chooser)
    OutlinedButton(
        onClick = {
            sharer.share(
                ShareRequest(0L, title, text, photoPath = null, includeRecipeFile = false, chooserTitle = chooser),
                onFailed = {},
            )
        },
        contentPadding = PaddingValues(horizontal = 14.dp),
        modifier = Modifier.padding(end = 12.dp).heightIn(min = 44.dp),
    ) {
        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(stringResource(Res.string.friends_invite_short), modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun PersonRow(
    person: Profile,
    onClick: (() -> Unit)? = null,
    subtitle: String = "@${person.username}",
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Avatar(person.name, person.avatarUrl, size = 44.dp)
        Column(Modifier.weight(1f)) {
            Text(person.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        actions()
    }
}

@Composable
internal fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge,
        color = LocalAccent.current,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 4.dp),
    )
}

@Composable
internal fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
    )
}
