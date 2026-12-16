package io.github.stableboy1.cookbook.ui.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.delete
import io.github.stableboy1.cookbook.resources.feed_delete_body
import io.github.stableboy1.cookbook.resources.feed_delete_title
import io.github.stableboy1.cookbook.resources.feed_empty
import io.github.stableboy1.cookbook.resources.chats_empty
import io.github.stableboy1.cookbook.resources.chats_tab
import io.github.stableboy1.cookbook.resources.chats_you
import io.github.stableboy1.cookbook.resources.feed_tab
import io.github.stableboy1.cookbook.resources.feed_hide_recipe
import io.github.stableboy1.cookbook.resources.feed_save
import io.github.stableboy1.cookbook.resources.feed_sent_to
import io.github.stableboy1.cookbook.resources.feed_sent_to_you
import io.github.stableboy1.cookbook.resources.feed_show_recipe
import io.github.stableboy1.cookbook.resources.feed_signed_out
import io.github.stableboy1.cookbook.resources.feed_sign_in
import io.github.stableboy1.cookbook.resources.feed_time_days
import io.github.stableboy1.cookbook.resources.feed_time_hours
import io.github.stableboy1.cookbook.resources.feed_time_minutes
import io.github.stableboy1.cookbook.resources.feed_time_now
import io.github.stableboy1.cookbook.resources.social_title
import io.github.stableboy1.cookbook.resources.feed_to_feed
import io.github.stableboy1.cookbook.resources.friends_requests_badge
import io.github.stableboy1.cookbook.resources.friends_title
import io.github.stableboy1.cookbook.resources.section_extra_info
import io.github.stableboy1.cookbook.resources.section_ingredients
import io.github.stableboy1.cookbook.resources.section_steps
import io.github.stableboy1.cookbook.social.Account
import io.github.stableboy1.cookbook.social.FeedPost
import io.github.stableboy1.cookbook.platform.PlatformBackHandler
import io.github.stableboy1.cookbook.social.Profile
import io.github.stableboy1.cookbook.ui.components.Avatar
import io.github.stableboy1.cookbook.ui.components.unitLabel
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/** One person you swapped recipes with directly, and everything sent between you (newest first). */
private class Chat(val with: Profile, val posts: List<FeedPost>)

/** Direct shares grouped by the other person; the chat with the newest post comes first. */
private fun chats(posts: List<FeedPost>): List<Chat> =
    posts.filter { it.sentTo != null }
        .groupBy { if (it.mine) it.sentTo!!.id else it.author.id }
        .map { (_, list) -> Chat(list.first().let { if (it.mine) it.sentTo!! else it.author }, list.sortedByDescending { it.createdAt }) }
        .sortedByDescending { it.posts.first().createdAt }

/**
 * Two tabs: the Feed (everything you and your friends posted for all friends) and Chats
 * (recipes sent straight to one person, never shown on the Feed). Pull down to refresh.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(viewModel: FeedViewModel, onBack: () -> Unit, onFriends: () -> Unit) {
    val account by viewModel.account.collectAsStateWithLifecycle()
    val feed by viewModel.feed.collectAsStateWithLifecycle()
    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var deleting by remember { mutableStateOf<FeedPost?>(null) }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { m -> snackbar.showSnackbar(getString(m.text) + (m.detail?.let { "\n($it)" } ?: "")) }
    }
    val signedIn = account is Account.SignedIn
    LaunchedEffect(signedIn) { if (signedIn) viewModel.refresh() }
    var tab by rememberSaveable { mutableStateOf(0) }
    var chatWith by rememberSaveable { mutableStateOf<String?>(null) }
    val allChats = remember(feed) { chats(feed.orEmpty()) }
    val openChat = allChats.firstOrNull { it.with.id == chatWith }
    PlatformBackHandler(enabled = openChat != null) { chatWith = null }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(openChat?.with?.name ?: stringResource(Res.string.social_title)) },
                navigationIcon = {
                    IconButton(onClick = { if (openChat != null) chatWith = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    val requests = friends.incoming.isNotEmpty()
                    IconButton(onClick = onFriends) {
                        BadgedBox(badge = { if (requests) Badge() }) {
                            Icon(
                                Icons.Filled.People,
                                contentDescription = stringResource(if (requests) Res.string.friends_requests_badge else Res.string.friends_title),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                account is Account.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                !signedIn -> Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(Res.string.feed_signed_out), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = onFriends, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                        Text(stringResource(Res.string.feed_sign_in), style = MaterialTheme.typography.titleMedium)
                    }
                }
                else -> PullToRefreshBox(
                    isRefreshing = viewModel.refreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val posts = when {
                        openChat != null -> openChat.posts
                        tab == 0 -> feed?.filter { it.sentTo == null }
                        else -> null
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                    ) {
                        if (openChat == null) {
                            item {
                                PrimaryTabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                                    Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(Res.string.feed_tab)) })
                                    Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(Res.string.chats_tab)) })
                                }
                            }
                        }
                        if (openChat == null && tab == 1) {
                            if (feed != null && allChats.isEmpty()) {
                                item {
                                    Text(
                                        stringResource(Res.string.chats_empty),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp),
                                    )
                                }
                            }
                            items(allChats, key = { it.with.id }) { chat -> ChatRow(chat) { chatWith = chat.with.id } }
                        }
                        if (posts != null && posts.isEmpty()) {
                            item {
                                Text(
                                    stringResource(Res.string.feed_empty),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(8.dp),
                                )
                            }
                        }
                        items(posts.orEmpty(), key = { it.id }) { post ->
                            PostCard(
                                post = post,
                                saving = post.id in viewModel.saving,
                                onSave = { viewModel.save(post) },
                                onDelete = { deleting = post },
                            )
                        }
                    }
                }
            }
        }
    }

    deleting?.let { post ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(Res.string.feed_delete_title)) },
            text = { Text(stringResource(Res.string.feed_delete_body, post.title)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(post)
                    deleting = null
                }) { Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

@Composable
private fun ChatRow(chat: Chat, onClick: () -> Unit) {
    val last = chat.posts.first()
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(chat.with.name, chat.with.avatarUrl, size = 48.dp)
            Column(Modifier.weight(1f)) {
                Text(chat.with.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    (if (last.mine) stringResource(Res.string.chats_you) + " " else "") + last.title,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(timeAgo(last.createdAt), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PostCard(post: FeedPost, saving: Boolean, onSave: () -> Unit, onDelete: () -> Unit) {
    var expanded by rememberSaveable(post.id) { mutableStateOf(false) }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            ) {
                Avatar(post.author.name, post.author.avatarUrl, size = 40.dp)
                Column(Modifier.weight(1f)) {
                    Text(post.author.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val where = when {
                        post.sentTo == null -> stringResource(Res.string.feed_to_feed)
                        !post.mine -> stringResource(Res.string.feed_sent_to_you)
                        else -> stringResource(Res.string.feed_sent_to, post.sentTo.name)
                    }
                    Text(
                        "$where · ${timeAgo(post.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Your own posts, and posts sent to you, can be removed.
                if (post.mine || post.sentTo != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = stringResource(Res.string.delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (post.photoUrl != null) {
                AsyncImage(
                    model = post.photoUrl,
                    contentDescription = post.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                )
            }
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(post.title, style = MaterialTheme.typography.headlineSmall)
                if (post.caption.isNotBlank()) {
                    Text(post.caption, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic)
                }
                if (expanded) RecipeDetails(post)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { expanded = !expanded }) {
                        Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                        Text(stringResource(if (expanded) Res.string.feed_hide_recipe else Res.string.feed_show_recipe))
                    }
                    Box(Modifier.weight(1f))
                    if (!post.mine) {
                        OutlinedButton(onClick = onSave, enabled = !saving, shape = MaterialTheme.shapes.large) {
                            if (saving) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Text(stringResource(Res.string.feed_save), modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeDetails(post: FeedPost) {
    val recipe = post.recipe
    if (recipe.ingredients.isNotEmpty()) {
        Text(stringResource(Res.string.section_ingredients), style = MaterialTheme.typography.titleMedium, color = LocalAccent.current)
        recipe.ingredients.forEach { ing ->
            val amount = listOf(ing.quantity, unitLabel(ing.unit)).filter { it.isNotBlank() }.joinToString(" ")
            Text(listOf(amount, ing.name).filter { it.isNotBlank() }.joinToString(" "), style = MaterialTheme.typography.bodyLarge)
        }
    }
    if (recipe.steps.isNotEmpty()) {
        Text(stringResource(Res.string.section_steps), style = MaterialTheme.typography.titleMedium, color = LocalAccent.current)
        recipe.steps.forEachIndexed { i, step -> Text("${i + 1}. $step", style = MaterialTheme.typography.bodyLarge) }
    }
    if (recipe.notes.isNotBlank()) {
        Text(stringResource(Res.string.section_extra_info), style = MaterialTheme.typography.titleMedium, color = LocalAccent.current)
        Text(recipe.notes, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalTime::class)
@Composable
private fun timeAgo(millis: Long): String {
    val minutes = ((Clock.System.now().toEpochMilliseconds() - millis) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> stringResource(Res.string.feed_time_now)
        minutes < 60 -> stringResource(Res.string.feed_time_minutes, minutes.toInt())
        minutes < 24 * 60 -> stringResource(Res.string.feed_time_hours, (minutes / 60).toInt())
        else -> stringResource(Res.string.feed_time_days, (minutes / (24 * 60)).toInt())
    }
}
