package io.github.stableboy1.cookbook.ui.social

import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.ui.text.font.FontWeight
import io.github.stableboy1.cookbook.resources.chat_view_recipe
import io.github.stableboy1.cookbook.resources.chats_sent_you
import io.github.stableboy1.cookbook.resources.chats_you_sent
import io.github.stableboy1.cookbook.resources.share_friends_done
import io.github.stableboy1.cookbook.ui.share.ShareToFriendsSheet
import io.github.stableboy1.cookbook.ui.components.easyPageFling
import io.github.stableboy1.cookbook.ui.components.slideTo
import io.github.stableboy1.cookbook.ui.components.screenLeaves
import io.github.stableboy1.cookbook.ui.components.screenArrives
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedVisibility
import io.github.stableboy1.cookbook.ui.components.LikeablePhoto
import io.github.stableboy1.cookbook.ui.report.showError
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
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
import androidx.compose.foundation.layout.width
import io.github.stableboy1.cookbook.ui.components.TappablePhoto
import io.github.stableboy1.cookbook.resources.chat_photo
import androidx.compose.material.icons.outlined.PhotoCamera
import io.github.stableboy1.cookbook.resources.search_clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.InputChip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.platform.PlatformBackHandler
import io.github.stableboy1.cookbook.platform.rememberPhotoPicker
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.chat_delete_title
import io.github.stableboy1.cookbook.resources.chat_empty
import io.github.stableboy1.cookbook.resources.chat_placeholder
import io.github.stableboy1.cookbook.resources.chat_send
import io.github.stableboy1.cookbook.resources.chats_empty
import io.github.stableboy1.cookbook.resources.chats_start
import io.github.stableboy1.cookbook.resources.chats_tab
import io.github.stableboy1.cookbook.resources.chats_you
import io.github.stableboy1.cookbook.resources.delete
import io.github.stableboy1.cookbook.resources.feed_delete_body
import io.github.stableboy1.cookbook.resources.feed_delete_title
import io.github.stableboy1.cookbook.resources.feed_empty
import io.github.stableboy1.cookbook.resources.feed_tab
import io.github.stableboy1.cookbook.resources.feed_time_days
import io.github.stableboy1.cookbook.resources.feed_time_hours
import io.github.stableboy1.cookbook.resources.feed_time_minutes
import io.github.stableboy1.cookbook.resources.feed_time_now
import io.github.stableboy1.cookbook.resources.friends_requests_badge
import io.github.stableboy1.cookbook.resources.friends_title
import io.github.stableboy1.cookbook.resources.notifications_title
import io.github.stableboy1.cookbook.resources.offline_banner
import io.github.stableboy1.cookbook.resources.post_comments
import io.github.stableboy1.cookbook.resources.post_like
import io.github.stableboy1.cookbook.resources.post_made_it_short
import io.github.stableboy1.cookbook.resources.post_made_it_count
import io.github.stableboy1.cookbook.resources.post_unlike
import io.github.stableboy1.cookbook.resources.section_extra_info
import io.github.stableboy1.cookbook.resources.section_ingredients
import io.github.stableboy1.cookbook.resources.section_steps
import io.github.stableboy1.cookbook.resources.servings_count
import io.github.stableboy1.cookbook.resources.social_title
import io.github.stableboy1.cookbook.resources.time_minutes
import io.github.stableboy1.cookbook.resources.vegetarian
import io.github.stableboy1.cookbook.social.Account
import io.github.stableboy1.cookbook.social.ChatMessage
import io.github.stableboy1.cookbook.social.FeedPost
import io.github.stableboy1.cookbook.social.PostRecipe
import io.github.stableboy1.cookbook.social.Profile
import io.github.stableboy1.cookbook.ui.components.AnimatedCount
import io.github.stableboy1.cookbook.ui.components.Avatar
import io.github.stableboy1.cookbook.ui.components.Burst
import io.github.stableboy1.cookbook.ui.components.Motion
import io.github.stableboy1.cookbook.ui.components.ShimmerImage
import io.github.stableboy1.cookbook.ui.components.VegetarianMark
import io.github.stableboy1.cookbook.ui.components.YumButton
import io.github.stableboy1.cookbook.ui.components.difficultyLabel
import io.github.stableboy1.cookbook.ui.components.readableWidth
import io.github.stableboy1.cookbook.ui.components.unitLabel
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Something in a chat: a recipe sent straight to one person, or a message. */
private sealed interface ChatItem {
    val time: Long
    val mine: Boolean
    class Recipe(val post: FeedPost) : ChatItem {
        override val time get() = post.createdAt
        override val mine get() = post.mine
    }
    class Text(val message: ChatMessage) : ChatItem {
        override val time get() = message.createdAt
        override val mine get() = message.mine
    }
}

/** You and one friend: recipes sent straight between you and messages, newest first. */
private class Chat(val with: Profile, val items: List<ChatItem>) {
    /** How many things your friend sent since you last looked. */
    fun unread(seen: Map<String, Long>?): Int {
        val since = maxOf(seen?.get(with.id) ?: 0L, seen?.get(CHATS_SINCE) ?: Long.MAX_VALUE)
        return items.count { !it.mine && it.time > since }
    }
}

/** Where counting unread messages started, in the "chats seen" map. */
private const val CHATS_SINCE = "*"

/** Chats with the newest activity first. Direct shares never show on the Feed. */
private fun chats(posts: List<FeedPost>, messages: List<ChatMessage>): List<Chat> {
    val items = posts.filter { it.sentTo != null }.map { (if (it.mine) it.sentTo!! else it.author) to ChatItem.Recipe(it) } +
        messages.map { (if (it.mine) it.to else it.from) to ChatItem.Text(it) }
    return items.groupBy { it.first.id }
        .map { (_, list) -> Chat(list.first().first, list.map { it.second }.sortedByDescending { it.time }) }
        .sortedByDescending { it.items.first().time }
}

/**
 * Two tabs: the Feed (everything you and your friends posted for all friends) and Chats
 * (recipes sent straight to one person, never shown on the Feed). Pull down to refresh.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    onBack: () -> Unit,
    onFriends: () -> Unit,
    onOpenPerson: (Profile) -> Unit = {},
    /** Opened straight into the chat with this friend (from their profile page). */
    initialChat: String? = null,
) {
    val account by viewModel.account.collectAsStateWithLifecycle()
    val feed by viewModel.feed.collectAsStateWithLifecycle()
    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var deleting by remember { mutableStateOf<FeedPost?>(null) }
    val reportProblem = io.github.stableboy1.cookbook.ui.report.LocalReportProblem.current
    LaunchedEffect(Unit) {
        viewModel.messages.collect { m ->
            val text = getString(m.text) + (m.detail?.let { "\n($it)" } ?: "")
            // An error (it has a technical reason): offer "Report".
            if (m.detail != null) snackbar.showError(text, reportProblem)
            else snackbar.showSnackbar(text)
        }
    }
    val signedIn = account is Account.SignedIn
    LaunchedEffect(signedIn) { if (signedIn) viewModel.refresh() }
    val pager = rememberPagerState { 2 }
    val tab = pager.targetPage
    val scope = rememberCoroutineScope()
    var chatWith by rememberSaveable { mutableStateOf(initialChat) }
    // Tapping a #tag shows only posts with that tag.
    var tagFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val allChats = remember(feed, chatMessages) { chats(feed.orEmpty(), chatMessages.orEmpty()) }
    fun chatOf(id: String?): Chat? = id?.let {
        allChats.firstOrNull { it.with.id == id } ?: friends.friends.firstOrNull { it.id == id }?.let { Chat(it, emptyList()) }
    }
    val openChat = chatOf(chatWith)
    // Unread numbers: counting starts now, with everything that is already there seen.
    val chatsSeen by viewModel.chatsSeen.collectAsStateWithLifecycle()
    val loaded = feed != null && chatMessages != null
    LaunchedEffect(loaded, chatsSeen == null) {
        if (loaded && chatsSeen == null) viewModel.markChatSeen(CHATS_SINCE, allChats.firstOrNull()?.items?.first()?.time ?: 0L)
    }
    LaunchedEffect(openChat?.with?.id, openChat?.items?.firstOrNull()?.time) {
        val newest = openChat?.items?.firstOrNull() ?: return@LaunchedEffect
        viewModel.markChatSeen(openChat.with.id, newest.time)
    }
    val unreadTotal = allChats.sumOf { it.unread(chatsSeen) }
    // Behind an open chat there's nothing to slide.
    val showTab = { page: Int -> if (openChat != null) pager.requestScrollToPage(page) else scope.launch { pager.slideTo(page) } }
    var commentsFor by rememberSaveable { mutableStateOf<String?>(null) }
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    LaunchedEffect(openChat?.with?.id, notifications) {
        openChat?.let { viewModel.markChatNotificationsRead(it.with.id) }
    }
    var showNotifications by rememberSaveable { mutableStateOf(false) }
    PlatformBackHandler(enabled = openChat != null && initialChat == null) { chatWith = null }
    // A photo post: take or pick a photo, then add some text in the sheet.
    var newPhoto by rememberSaveable { mutableStateOf<String?>(null) }
    val photoPicker = rememberPhotoPicker(onPhoto = { newPhoto = it }, onError = {})
    var choosingSource by rememberSaveable { mutableStateOf(false) }
    var pickingRecipe by rememberSaveable { mutableStateOf(false) }
    var recipeToPost by remember { mutableStateOf<io.github.stableboy1.cookbook.data.Recipe?>(null) }
    if (choosingSource) {
        NewPostSourceSheet(
            onCamera = { choosingSource = false; photoPicker.takePicture() },
            onGallery = { choosingSource = false; photoPicker.pickFromGallery() },
            onDismiss = { choosingSource = false },
            onRecipe = { choosingSource = false; pickingRecipe = true },
        )
    }
    if (pickingRecipe) {
        val mine by viewModel.myRecipes.collectAsStateWithLifecycle(initialValue = emptyList())
        PickRecipeSheet(
            recipes = mine,
            onPick = { id ->
                pickingRecipe = false
                scope.launch { recipeToPost = viewModel.myRecipe(id) }
            },
            onDismiss = { pickingRecipe = false },
        )
    }
    recipeToPost?.let { recipe ->
        ShareToFriendsSheet(
            recipe = recipe,
            social = viewModel.social,
            onSignIn = { recipeToPost = null; onFriends() },
            onDone = { error ->
                recipeToPost = null
                scope.launch {
                    if (error == null) snackbar.showSnackbar(getString(Res.string.share_friends_done))
                    else snackbar.showError(getString(error.problem.message()) + (error.detail?.let { "\n($it)" } ?: ""), reportProblem)
                }
            },
            onDismiss = { recipeToPost = null },
            startWithFeed = true,
        )
    }
    // The whole recipe of a post.
    var openRecipe by rememberSaveable { mutableStateOf<String?>(null) }
    feed?.firstOrNull { it.id == openRecipe }?.let { post ->
        SharedRecipeSheet(
            title = post.title,
            recipe = post.recipe,
            photoUrl = post.photoUrl,
            saving = post.id in viewModel.saving,
            saved = post.id in viewModel.savedKeys,
            onSave = if (post.mine) null else ({ viewModel.save(post) }),
            onDismiss = { openRecipe = null },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    val friend = openChat?.with
                    if (friend == null) {
                        Text(stringResource(Res.string.social_title))
                    } else {
                        // Tap your friend's name to open their page.
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.clip(MaterialTheme.shapes.medium).clickable { onOpenPerson(friend) }
                                .heightIn(min = 48.dp).padding(end = 12.dp),
                        ) {
                            Avatar(friend.name, friend.avatarUrl, size = 38.dp)
                            Text(friend.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { if (openChat != null && initialChat == null) chatWith = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    if (signedIn) {
                        val unread = notifications.count { !it.read }
                        IconButton(onClick = { showNotifications = true }) {
                            BadgedBox(badge = {
                                androidx.compose.animation.AnimatedVisibility(
                                    unread > 0,
                                    enter = androidx.compose.animation.scaleIn(
                                        androidx.compose.animation.core.spring(dampingRatio = 0.35f),
                                    ),
                                ) { Badge { Text(if (unread > 9) "9+" else "$unread") } }
                            }) {
                                Icon(Icons.Outlined.Notifications, contentDescription = stringResource(Res.string.notifications_title))
                            }
                        }
                    }
                    val requests = friends.incoming.isNotEmpty()
                    IconButton(onClick = onFriends) {
                        BadgedBox(badge = { if (requests) Badge() }) {
                            Icon(
                                Icons.Outlined.People,
                                contentDescription = stringResource(if (requests) Res.string.friends_requests_badge else Res.string.friends_title),
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            // One "New post" button under the Feed (not in Chats or an open chat).
            AnimatedVisibility(
                signedIn && tab == 0 && openChat == null,
                enter = fadeIn(tween(Motion.SHORT)) + expandVertically(tween(Motion.SHORT)),
                exit = fadeOut(tween(Motion.SHORT)) + shrinkVertically(tween(Motion.SHORT)),
            ) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    NewPostButton(
                        onClick = { choosingSource = true },
                        modifier = Modifier.readableWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize().readableWidth()) {
            when {
                account is Account.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                !signedIn -> SocialWelcome(
                    onCreate = { viewModel.social.signInMode.value = true; onFriends() },
                    onSignIn = { viewModel.social.signInMode.value = false; onFriends() },
                )
                else -> PullToRefreshBox(
                    isRefreshing = viewModel.refreshing,
                    onRefresh = viewModel::refresh,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // Opening a chat (and going back) moves like any other screen.
                    AnimatedContent(
                        targetState = openChat?.with?.id,
                        transitionSpec = {
                            if (initialChat != null) EnterTransition.None togetherWith ExitTransition.None
                            else (screenArrives(targetState != null) togetherWith screenLeaves(targetState != null)).using(null)
                        },
                    ) { chatId ->
                        val chat = chatOf(chatId)
                        if (chat != null) {
                            ChatView(
                                chat = chat,
                                viewModel = viewModel,
                                onDeletePost = { deleting = it },
                                onComments = { commentsFor = it.id },
                                onOpenRecipe = { openRecipe = it.id },
                            )
                            return@AnimatedContent
                        }
                        Column(Modifier.fillMaxSize()) {
                            PrimaryTabRow(contentColor = LocalAccent.current, selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                                Tab(selected = tab == 0, onClick = { showTab(0) }, text = { Text(stringResource(Res.string.feed_tab)) })
                                Tab(selected = tab == 1, onClick = { showTab(1) }, text = {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(stringResource(Res.string.chats_tab))
                                        if (unreadTotal > 0) UnreadBadge(unreadTotal)
                                    }
                                })
                            }
                            HorizontalPager(pager, modifier = Modifier.weight(1f), flingBehavior = easyPageFling(pager)) { page ->
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                                ) {
                                    if (viewModel.offline) {
                                        item(key = "offline") { OfflineBanner(Modifier.animateItem()) }
                                    }
                                    if (page == 1) {
                                        if (feed != null && allChats.isEmpty()) {
                                            item {
                                                Text(
                                                    stringResource(Res.string.chats_empty),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(8.dp),
                                                )
                                            }
                                        }
                                        items(allChats, key = { it.with.id }) { c ->
                                            Box(Modifier.animateItem()) { ChatRow(c, c.unread(chatsSeen)) { chatWith = c.with.id } }
                                        }
                                        val others = friends.friends.filter { f -> allChats.none { it.with.id == f.id } }
                                        if (others.isNotEmpty()) {
                                            item { SectionTitle(stringResource(Res.string.chats_start)) }
                                            items(others, key = { "friend-" + it.id }) { friend ->
                                                ChatRow(Chat(friend, emptyList()), 0) { chatWith = friend.id }
                                            }
                                        }
                                        return@LazyColumn
                                    }
                                    val posts = feed?.filter { it.sentTo == null && (tagFilter == null || it.recipe.tags.any { t -> t.equals(tagFilter, ignoreCase = true) }) }
                                    tagFilter?.let { t ->
                                        item(key = "tag-filter") {
                                            InputChip(
                                                selected = true,
                                                onClick = { tagFilter = null },
                                                label = { Text("#${hashtag(t)}") },
                                                trailingIcon = { Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.search_clear), modifier = Modifier.size(18.dp)) },
                                                modifier = Modifier.padding(start = 4.dp),
                                            )
                                        }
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
                                            modifier = Modifier.animateItem(),
                                            post = post,
                                            saving = post.id in viewModel.saving,
                                            saved = post.id in viewModel.savedKeys,
                                            onSave = { viewModel.save(post) },
                                            onDelete = { deleting = post },
                                            onLike = { viewModel.toggleLike(post) },
                                            onComments = { commentsFor = post.id },
                                            onAuthor = { onOpenPerson(post.author) },
                                            onTag = { tagFilter = it },
                                            onOpen = { openRecipe = post.id },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    newPhoto?.let { path ->
        NewPhotoSheet(
            photoPath = path,
            sending = viewModel.sending,
            onPost = { text -> viewModel.postPhoto(path, text) { newPhoto = null } },
            onDismiss = {
                if (!viewModel.sending) {
                    viewModel.discardPhoto(path)
                    newPhoto = null
                }
            },
        )
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = notifications,
            posts = feed.orEmpty(),
            onOpen = { n ->
                showNotifications = false
                viewModel.markNotificationsRead()
                when (n.kind) {
                    "friend_request", "friend_accepted" -> onFriends()
                    "message", "share" -> chatWith = n.actor.id
                    "comment", "reply", "made_it", "comment_heart" -> {
                        showTab(0)
                        if (feed?.any { it.id == n.postId } == true) commentsFor = n.postId
                    }
                    else -> showTab(0)
                }
            },
            onClear = {
                viewModel.clearNotifications()
                showNotifications = false
            },
            onDismiss = {
                showNotifications = false
                viewModel.markNotificationsRead()
            },
        )
    }

    commentsFor?.let { id ->
        val post = feed?.firstOrNull { it.id == id }
        if (post == null) {
            commentsFor = null
        } else {
            CommentsSheet(post = post, viewModel = viewModel, onDismiss = { commentsFor = null })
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

/** How many are unread, as a small green pill. */
@Composable
private fun UnreadBadge(count: Int) {
    Badge(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
        Text(if (count > 9) "9+" else "$count", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(2.dp))
    }
}

@Composable
private fun ChatRow(chat: Chat, unread: Int, onClick: () -> Unit) {
    val last = chat.items.firstOrNull()
    val fresh = unread > 0
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Avatar(chat.with.name, chat.with.avatarUrl, size = 48.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    chat.with.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (fresh) FontWeight.ExtraBold else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    when (last) {
                        null -> "@" + chat.with.username
                        is ChatItem.Recipe -> stringResource(if (last.mine) Res.string.chats_you_sent else Res.string.chats_sent_you, last.post.title)
                        is ChatItem.Text -> (if (last.mine) stringResource(Res.string.chats_you) + " " else "") + last.message.body
                    },
                    color = if (fresh) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (fresh) FontWeight.Bold else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (last != null) {
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        timeAgo(last.time),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (fresh) FontWeight.Bold else null,
                        color = if (fresh) LocalAccent.current else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (fresh) UnreadBadge(unread)
                }
            }
        }
    }
}

/** One chat: newest at the bottom, a message field below. */
@Composable
private fun ChatView(
    chat: Chat,
    viewModel: FeedViewModel,
    onDeletePost: (FeedPost) -> Unit,
    onComments: (FeedPost) -> Unit,
    onOpenRecipe: (FeedPost) -> Unit,
) {
    var text by rememberSaveable(chat.with.id) { mutableStateOf("") }
    var deleting by remember { mutableStateOf<ChatMessage?>(null) }
    // A photo for this chat: camera or gallery, then send it (with the typed text, if any).
    var choosingPhoto by remember { mutableStateOf(false) }
    val photoPicker = rememberPhotoPicker(
        onPhoto = { path ->
            val sent = text
            viewModel.sendPhotoMessage(chat.with, path, sent) { text = text.removePrefix(sent) }
        },
        onError = {},
    )
    if (choosingPhoto) {
        NewPostSourceSheet(
            onCamera = { choosingPhoto = false; photoPicker.takePicture() },
            onGallery = { choosingPhoto = false; photoPicker.pickFromGallery() },
            onDismiss = { choosingPhoto = false },
        )
    }
    Column(Modifier.fillMaxSize()) {
        LazyColumn(
            reverseLayout = true,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            if (chat.items.isEmpty()) {
                item {
                    Text(
                        stringResource(Res.string.chat_empty, chat.with.name),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
            itemsIndexed(chat.items, key = { _, it -> (it as? ChatItem.Recipe)?.post?.id ?: (it as ChatItem.Text).message.id }) { i, item ->
                Column(Modifier.animateItem(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // One time above messages that belong together, instead of one in every bubble.
                    val older = chat.items.getOrNull(i + 1)
                    val time = timeAgo(item.time)
                    if (older == null || (item.time - older.time > CHAT_PAUSE && timeAgo(older.time) != time)) {
                        Text(
                            time,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
                        )
                    }
                    when (item) {
                        is ChatItem.Recipe -> ChatRecipe(
                            post = item.post,
                            saving = item.post.id in viewModel.saving,
                            saved = item.post.id in viewModel.savedKeys,
                            onOpen = { onOpenRecipe(item.post) },
                            onSave = { viewModel.save(item.post) },
                            onDelete = { onDeletePost(item.post) },
                            onLike = { viewModel.toggleLike(item.post) },
                            onComments = { onComments(item.post) },
                        )
                        is ChatItem.Text -> Bubble(item.message, onLongPress = { if (item.message.mine) deleting = item.message })
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
        ) {
            IconButton(onClick = { choosingPhoto = true }, enabled = !viewModel.sending) {
                if (viewModel.sending) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = stringResource(Res.string.chat_photo), tint = LocalAccent.current)
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(2000) },
                placeholder = { Text(stringResource(Res.string.chat_placeholder)) },
                shape = MaterialTheme.shapes.extraLarge,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    // Cleared once it's really sent; anything typed meanwhile stays.
                    val sent = text
                    viewModel.sendMessage(chat.with, sent) { text = text.removePrefix(sent) }
                },
                enabled = text.isNotBlank() && !viewModel.sendingText,
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = stringResource(Res.string.chat_send), tint = LocalAccent.current)
            }
        }
    }
    deleting?.let { message ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(Res.string.chat_delete_title)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteMessage(message)
                    deleting = null
                }) { Text(stringResource(Res.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

/** A message: yours on the right in green, theirs on the left. Long-press yours to delete it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(message: ChatMessage, onLongPress: () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (message.mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = if (message.mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = if (message.mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.widthIn(max = 300.dp).combinedClickable(onClick = {}, onLongClick = onLongPress),
        ) {
            Column(Modifier.padding(horizontal = if (message.photoUrl != null) 4.dp else 14.dp, vertical = if (message.photoUrl != null) 4.dp else 8.dp)) {
                if (message.photoUrl != null) {
                    TappablePhoto(
                        model = message.photoUrl,
                        contentDescription = message.text.ifBlank { null },
                        corner = 16.dp,
                        modifier = Modifier.width(240.dp).aspectRatio(1f).clip(MaterialTheme.shapes.medium),
                    )
                }
                if (message.text.isNotBlank()) {
                    Text(
                        message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = if (message.photoUrl != null) Modifier.padding(horizontal = 10.dp, vertical = 4.dp) else Modifier,
                    )
                }
            }
        }
    }
}

/** A longer silence than this in a chat gets a new time. */
private const val CHAT_PAUSE = 30 * 60_000L

/** A recipe in a chat: a small card, yours on the right. Tap it for the whole recipe, long-press to delete it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatRecipe(
    post: FeedPost,
    saving: Boolean,
    saved: Boolean,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onLike: () -> Unit,
    onComments: () -> Unit,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = if (post.mine) Alignment.CenterEnd else Alignment.CenterStart) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            modifier = Modifier.widthIn(max = 340.dp).fillMaxWidth(0.92f).clip(MaterialTheme.shapes.large)
                .combinedClickable(onClick = onOpen, onLongClick = onDelete, onLongClickLabel = stringResource(Res.string.delete)),
        ) {
            Column {
                Row(Modifier.height(IntrinsicSize.Min)) {
                    if (post.photoUrl != null) {
                        ShimmerImage(post.photoUrl, contentDescription = null, modifier = Modifier.width(104.dp).heightIn(min = 104.dp).fillMaxHeight())
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(post.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val info = listOfNotNull(
                            post.recipe.minutes?.let { stringResource(Res.string.time_minutes, it) },
                            difficultyLabel(post.recipe.difficulty)?.let { stringResource(it) },
                        )
                        if (info.isNotEmpty()) {
                            Text(info.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            stringResource(Res.string.chat_view_recipe),
                            style = MaterialTheme.typography.labelLarge,
                            color = LocalAccent.current,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
                if (post.caption.isNotBlank()) {
                    Text(post.caption, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp))
                }
                PostActions(post, saving, saved, onSave, onLike, onComments, madeIt = false) {}
            }
        }
    }
}

@Composable
private fun DeletePostButton(onDelete: () -> Unit) {
    IconButton(onClick = onDelete) {
        Icon(
            Icons.Outlined.Delete,
            contentDescription = stringResource(Res.string.delete),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** Like, comments, "I made this" and Save, in one row. */
@Composable
private fun PostActions(
    post: FeedPost,
    saving: Boolean,
    saved: Boolean,
    onSave: () -> Unit,
    onLike: () -> Unit,
    onComments: () -> Unit,
    madeIt: Boolean,
    extra: @Composable () -> Unit = {},
) {
    val tight = PaddingValues(horizontal = 6.dp)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 10.dp, bottom = 2.dp)) {
        YumButton(
            liked = post.likedByMe,
            count = post.likes,
            onClick = onLike,
            contentDescription = stringResource(if (post.likedByMe) Res.string.post_unlike else Res.string.post_like),
            contentPadding = tight,
        )
        TextButton(onClick = onComments, contentPadding = tight) {
            Icon(
                Icons.Outlined.ChatBubbleOutline,
                contentDescription = stringResource(Res.string.post_comments),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            if (post.comments.isNotEmpty()) AnimatedCount(post.comments.size, Modifier.padding(start = 6.dp))
        }
        Box(Modifier.weight(1f)) {
            // A little celebration when your own "I made this" photo arrives.
            if (madeIt) Burst(trigger = post.comments.count { it.madeIt && it.mine }) {
                TextButton(onClick = onComments, contentPadding = tight) {
                    AnimatedContent(
                        targetState = post.comments.count { it.madeIt },
                        transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.7f)) togetherWith fadeOut() },
                        label = "madeIt",
                    ) { n ->
                        Text(
                            if (n > 0) stringResource(Res.string.post_made_it_count, n) else stringResource(Res.string.post_made_it_short),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        extra()
        if (!post.mine && !post.recipe.photoOnly) SaveChip(saving, saved, onSave)
    }
}

/** A post on the Feed. Tap the title for the whole recipe. */
@Composable
private fun PostCard(
    post: FeedPost,
    saving: Boolean,
    saved: Boolean,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onLike: () -> Unit,
    onComments: () -> Unit,
    onAuthor: () -> Unit,
    onTag: (String) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 52.dp).padding(start = 6.dp, end = 4.dp)) {
                // Tap the name or picture to open their profile page.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f, fill = false).clip(MaterialTheme.shapes.medium).clickable(onClick = onAuthor)
                        .heightIn(min = 48.dp).padding(horizontal = 8.dp),
                ) {
                    Avatar(post.author.name, post.author.avatarUrl, size = 34.dp)
                    Text(
                        post.author.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text("· " + timeAgo(post.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                if (post.mine) {
                    Box(Modifier.weight(0.001f))
                    DeletePostButton(onDelete)
                }
            }
            if (post.photoUrl != null) {
                LikeablePhoto(
                    model = post.photoUrl,
                    contentDescription = post.title,
                    liked = post.likedByMe,
                    onLike = onLike,
                    // A plain photo post keeps its height: the photo is all there is.
                    modifier = Modifier.fillMaxWidth().aspectRatio(if (post.recipe.photoOnly) 4f / 3f else 1.7f),
                )
            }
            val padding = Modifier.padding(horizontal = 16.dp)
            if (!post.recipe.photoOnly) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                        .clickable(onClickLabel = stringResource(Res.string.chat_view_recipe), onClick = onOpen)
                        .heightIn(min = 48.dp).then(padding).padding(vertical = 8.dp),
                ) {
                    Text(
                        post.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (post.recipe.vegetarian) VegetarianMark()
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = LocalAccent.current)
                }
            }
            if (post.caption.isNotBlank()) {
                Text(post.caption, style = MaterialTheme.typography.bodyLarge, modifier = padding.padding(top = if (post.recipe.photoOnly) 12.dp else 0.dp))
            }
            // The recipe's tags as #hashtags; tap one to see only posts with it.
            if (post.recipe.tags.isNotEmpty()) {
                FlowRow(modifier = Modifier.padding(horizontal = 10.dp)) {
                    post.recipe.tags.take(6).forEach { tag ->
                        Text(
                            "#" + hashtag(tag),
                            style = MaterialTheme.typography.bodyMedium,
                            color = LocalAccent.current,
                            modifier = Modifier.clip(MaterialTheme.shapes.small).clickable { onTag(tag) }.padding(horizontal = 6.dp, vertical = 8.dp),
                        )
                    }
                }
            }
            PostActions(post, saving, saved, onSave, onLike, onComments, madeIt = !post.recipe.photoOnly)
        }
    }
}

/** "Quick dinner" -> "quickdinner", like a hashtag. */
internal fun hashtag(tag: String): String = tag.lowercase().filter { it.isLetterOrDigit() || it == '_' }.ifEmpty { tag }

@Composable
internal fun RecipeDetails(recipe: PostRecipe) {
    val info = listOfNotNull(
        recipe.servings?.let { pluralStringResource(Res.plurals.servings_count, it, it) },
        recipe.minutes?.let { stringResource(Res.string.time_minutes, it) },
        difficultyLabel(recipe.difficulty)?.let { stringResource(it) },
        if (recipe.vegetarian) stringResource(Res.string.vegetarian) else null,
    )
    if (info.isNotEmpty()) {
        Text(info.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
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
internal fun timeAgo(millis: Long): String {
    val minutes = ((Clock.System.now().toEpochMilliseconds() - millis) / 60_000).coerceAtLeast(0)
    return when {
        minutes < 1 -> stringResource(Res.string.feed_time_now)
        minutes < 60 -> stringResource(Res.string.feed_time_minutes, minutes.toInt())
        minutes < 24 * 60 -> stringResource(Res.string.feed_time_hours, (minutes / 60).toInt())
        else -> stringResource(Res.string.feed_time_days, (minutes / (24 * 60)).toInt())
    }
}

/** Shown instead of an error when there's no internet; pulling down tries again. */
@Composable
internal fun OfflineBanner(modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(Res.string.offline_banner), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
