package io.github.stableboy1.cookbook.ui.social

import androidx.compose.material.icons.outlined.Search
import io.github.stableboy1.cookbook.resources.person_search
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import io.github.stableboy1.cookbook.ui.components.SlidingRow
import io.github.stableboy1.cookbook.ui.components.rememberTabSlide
import io.github.stableboy1.cookbook.ui.components.rememberPhotoOrigin
import io.github.stableboy1.cookbook.ui.components.photoOrigin
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.resources.person_showcase_pick
import io.github.stableboy1.cookbook.resources.person_showcase_title
import io.github.stableboy1.cookbook.resources.person_showcase_hint
import io.github.stableboy1.cookbook.resources.person_showcase_latest
import io.github.stableboy1.cookbook.resources.person_showcase_empty
import io.github.stableboy1.cookbook.resources.person_showcase_my_recipes
import io.github.stableboy1.cookbook.resources.person_showcase_my_posts
import io.github.stableboy1.cookbook.resources.save
import io.github.stableboy1.cookbook.resources.social_error_failed
import io.github.stableboy1.cookbook.social.FeedPost
import io.github.stableboy1.cookbook.ui.components.ShimmerImage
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.friend_accept
import io.github.stableboy1.cookbook.resources.friend_add
import io.github.stableboy1.cookbook.resources.friend_recipes_empty
import io.github.stableboy1.cookbook.resources.friend_recipes_not_shared
import io.github.stableboy1.cookbook.resources.friend_remove
import io.github.stableboy1.cookbook.resources.friend_remove_body
import io.github.stableboy1.cookbook.resources.friend_remove_title
import io.github.stableboy1.cookbook.resources.person_edit
import io.github.stableboy1.cookbook.resources.person_friends_tab
import io.github.stableboy1.cookbook.resources.person_is_friend
import io.github.stableboy1.cookbook.resources.person_message
import io.github.stableboy1.cookbook.resources.person_no_friends
import io.github.stableboy1.cookbook.resources.person_not_friends
import io.github.stableboy1.cookbook.resources.person_open_photo
import io.github.stableboy1.cookbook.resources.person_recipes_tab
import io.github.stableboy1.cookbook.resources.person_requested
import io.github.stableboy1.cookbook.resources.person_showcase
import io.github.stableboy1.cookbook.resources.try_again
import io.github.stableboy1.cookbook.social.Account
import io.github.stableboy1.cookbook.social.FriendRecipe
import io.github.stableboy1.cookbook.social.Profile
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.ui.components.Avatar
import io.github.stableboy1.cookbook.ui.components.FullScreenPhoto
import io.github.stableboy1.cookbook.ui.components.TappablePhoto
import io.github.stableboy1.cookbook.ui.components.readableWidth
import io.github.stableboy1.cookbook.ui.report.showError
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/**
 * Someone's profile page: their photo (tap for full screen), name and a line about them,
 * Message or Add friend, a showcase of their latest Feed photos, and tabs with the recipes
 * they share and their friends. Also your own page (with Edit profile).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonScreen(
    viewModel: FeedViewModel,
    personId: String,
    onBack: () -> Unit,
    onMessage: (Profile) -> Unit,
    onOpenPerson: (Profile) -> Unit,
    onEditProfile: () -> Unit,
) {
    val account by viewModel.account.collectAsStateWithLifecycle()
    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val feed by viewModel.feed.collectAsStateWithLifecycle()
    val me = (account as? Account.SignedIn)?.profile
    val isMe = me?.id == personId
    val isFriend = friends.friends.any { it.id == personId }
    val incoming = friends.incoming.any { it.id == personId }
    val outgoing = friends.outgoing.any { it.id == personId }
    val known = if (isMe) me else (friends.friends + friends.incoming + friends.outgoing + friends.suggestions).firstOrNull { it.id == personId }
    var fetched by remember { mutableStateOf<Profile?>(null) }
    val person = known ?: fetched
    var recipes by remember { mutableStateOf<List<FriendRecipe>?>(null) }
    var theirFriends by remember { mutableStateOf<List<Profile>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    var tab by rememberSaveable { mutableStateOf(0) }
    val slide = rememberTabSlide(tab) { tab = it }
    val avatarOrigin = rememberPhotoOrigin(corner = 38.dp)
    var query by rememberSaveable { mutableStateOf("") }
    var openRecipe by rememberSaveable { mutableStateOf<Long?>(null) }
    var removing by remember { mutableStateOf(false) }
    var photoOpen by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val reportProblem = io.github.stableboy1.cookbook.ui.report.LocalReportProblem.current

    LaunchedEffect(Unit) {
        viewModel.messages.collect { m ->
            val text = getString(m.text) + (m.detail?.let { "\n($it)" } ?: "")
            if (m.detail != null) snackbar.showError(text, reportProblem) else snackbar.showSnackbar(text)
        }
    }
    LaunchedEffect(Unit) { if (feed == null) viewModel.refresh() }
    LaunchedEffect(personId, attempt) {
        if (known == null) {
            fetched = try {
                viewModel.social.profile(personId)
            } catch (e: SocialException) {
                failed = true
                null
            }
        }
    }
    // Recipes and friends are only shown to friends (and to yourself).
    LaunchedEffect(person?.id, isFriend, isMe, attempt) {
        val p = person ?: return@LaunchedEffect
        if (!isFriend && !isMe) return@LaunchedEffect
        failed = false
        try {
            theirFriends = viewModel.social.friendsOf(p.id)
            if (isFriend) recipes = if (p.shareRecipes) viewModel.social.friendRecipes(p) else emptyList()
        } catch (e: SocialException) {
            failed = true
        }
    }

    // The posts they picked, else their latest Feed posts with a photo (what friends can see anyway).
    val photoPosts = feed.orEmpty().filter { it.author.id == personId && it.sentTo == null && it.photoUrl != null }
    val picked = person?.showcase.orEmpty().mapNotNull { id -> photoPosts.firstOrNull { it.id == id } }
    val pickedRecipes = person?.showcaseRecipes.orEmpty()
    // Picked recipes first, then picked posts; nothing picked = the latest Feed photos.
    val showcase: List<Pair<String, String?>> =
        if (pickedRecipes.isEmpty() && picked.isEmpty()) photoPosts.take(3).map { it.title to it.photoUrl }
        else (pickedRecipes.map { it.title to it.photo } + picked.map { it.title to it.photoUrl }).take(3)
    val photoRecipes by viewModel.photoRecipes.collectAsStateWithLifecycle(initialValue = emptyList())
    var pickingShowcase by remember { mutableStateOf(false) }
    val showTabs = isMe || isFriend

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (person == null) {
                if (failed) {
                    Column(Modifier.padding(20.dp)) {
                        OfflineBanner()
                        TextButton(onClick = { attempt++ }) { Text(stringResource(Res.string.try_again)) }
                    }
                } else {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }
                return@Box
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize().navigationBarsPadding().readableWidth(),
            ) {
                item(key = "head") {
                    Column(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            val photo = person.avatarUrl
                            Avatar(
                                person.name,
                                photo,
                                size = 76.dp,
                                modifier = if (photo != null) {
                                    Modifier.photoOrigin(avatarOrigin).clip(CircleShape).clickable(onClickLabel = stringResource(Res.string.person_open_photo)) { photoOpen = true }
                                } else {
                                    Modifier
                                },
                            )
                            Column(Modifier.weight(1f)) {
                                Text(person.name, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                                Text("@${person.username}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (person.bio.isNotBlank()) Text(person.bio, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 2.dp))
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        ) {
                            val wide = Modifier.weight(1f).heightIn(min = 52.dp)
                            when {
                                isMe -> OutlinedButton(onClick = onEditProfile, shape = MaterialTheme.shapes.large, modifier = wide) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null)
                                    Text(stringResource(Res.string.person_edit), modifier = Modifier.padding(start = 8.dp))
                                }
                                isFriend -> {
                                    Button(onClick = { onMessage(person) }, shape = MaterialTheme.shapes.large, modifier = wide) {
                                        Icon(Icons.AutoMirrored.Outlined.Chat, contentDescription = null)
                                        Text(stringResource(Res.string.person_message), modifier = Modifier.padding(start = 8.dp))
                                    }
                                    OutlinedButton(onClick = { removing = true }, shape = MaterialTheme.shapes.large, modifier = wide) {
                                        Icon(Icons.Outlined.Check, contentDescription = null)
                                        Text(stringResource(Res.string.person_is_friend), modifier = Modifier.padding(start = 8.dp))
                                    }
                                }
                                incoming -> Button(
                                    onClick = { viewModel.acceptFriend(person) },
                                    shape = MaterialTheme.shapes.large,
                                    modifier = wide,
                                ) {
                                    Icon(Icons.Outlined.Check, contentDescription = null)
                                    Text(stringResource(Res.string.friend_accept), modifier = Modifier.padding(start = 8.dp))
                                }
                                outgoing -> OutlinedButton(onClick = {}, enabled = false, shape = MaterialTheme.shapes.large, modifier = wide) {
                                    Text(stringResource(Res.string.person_requested))
                                }
                                else -> Button(onClick = { viewModel.addFriend(person) }, shape = MaterialTheme.shapes.large, modifier = wide) {
                                    Icon(Icons.Outlined.PersonAdd, contentDescription = null)
                                    Text(stringResource(Res.string.friend_add), modifier = Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                    }
                }

                // Your own page always shows it, so you can pick dishes even before posting on the Feed.
                if (showcase.isNotEmpty() || isMe) {
                    item(key = "showcase") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    stringResource(Res.string.person_showcase),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    modifier = Modifier.weight(1f),
                                )
                                // Your own page: pick which 3 dishes friends see first.
                                if (isMe) TextButton(onClick = { pickingShowcase = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(stringResource(Res.string.person_showcase_pick), modifier = Modifier.padding(start = 6.dp))
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (showcase.isEmpty()) {
                                    Text(stringResource(Res.string.person_showcase_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                }
                                showcase.forEach { (title, photo) ->
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TappablePhoto(
                                            model = photo,
                                            contentDescription = title,
                                            corner = 16.dp,
                                            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium),
                                        )
                                        Text(
                                            title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                // Keeps photos the same size when there are fewer than three.
                                if (showcase.isNotEmpty()) repeat(3 - showcase.size) { Box(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                if (!showTabs) {
                    item(key = "not-friends") {
                        Text(
                            stringResource(Res.string.person_not_friends, person.name),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                        )
                    }
                    return@LazyColumn
                }

                // Your own page has no Recipes tab: your cookbook is right on Home.
                val recipeTab = !isMe
                val shownTab = if (recipeTab) tab else 1
                item(key = "tabs") {
                    if (recipeTab) {
                        PrimaryTabRow(contentColor = LocalAccent.current, selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
                            Tab(selected = tab == 0, onClick = { slide.show(0) }, text = {
                                Text(stringResource(Res.string.person_recipes_tab, recipes?.size ?: 0))
                            })
                            Tab(selected = tab == 1, onClick = { slide.show(1) }, text = {
                                Text(stringResource(Res.string.person_friends_tab, theirFriends?.size ?: 0))
                            })
                        }
                    } else {
                        SectionTitle(stringResource(Res.string.person_friends_tab, theirFriends?.size ?: 0))
                    }
                }
                if (failed) {
                    item(key = "failed") {
                        Column {
                            OfflineBanner()
                            TextButton(onClick = { attempt++ }) { Text(stringResource(Res.string.try_again)) }
                        }
                    }
                } else if (shownTab == 0) {
                    val list = recipes
                    when {
                        list == null -> item(key = "loading") { Box(Modifier.fillMaxWidth().padding(24.dp)) { CircularProgressIndicator(Modifier.align(Alignment.Center)) } }
                        list.isEmpty() -> item(key = "empty") {
                            SlidingRow(slide) { Text(
                                stringResource(if (person.shareRecipes) Res.string.friend_recipes_empty else Res.string.friend_recipes_not_shared, person.name),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                            ) }
                        }
                        else -> {
                            // A handful is easy to look through; more get a search field.
                            if (list.size > 6) item(key = "search") {
                                OutlinedTextField(
                                    value = query,
                                    onValueChange = { query = it },
                                    placeholder = { Text(stringResource(Res.string.person_search, person.name), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.extraLarge,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            val found = list.filter { r ->
                                val q = query.trim()
                                r.title.contains(q, ignoreCase = true) || r.recipe.tags.any { it.contains(q, ignoreCase = true) }
                            }
                            items(found.chunked(2), key = { "r" + it.first().localId }) { pair ->
                                SlidingRow(slide) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        pair.forEach { recipe ->
                                            val key = "${recipe.owner.id}/${recipe.localId}"
                                            FriendRecipeTile(
                                                recipe,
                                                saving = key in viewModel.saving,
                                                saved = key in viewModel.savedKeys,
                                                onSave = { viewModel.save(recipe) },
                                                onOpen = { openRecipe = recipe.localId },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        if (pair.size == 1) Box(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val list = theirFriends
                    when {
                        list == null -> item(key = "loading") { Box(Modifier.fillMaxWidth().padding(24.dp)) { CircularProgressIndicator(Modifier.align(Alignment.Center)) } }
                        list.isEmpty() -> item(key = "empty") {
                            Text(stringResource(Res.string.person_no_friends), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
                        }
                        else -> items(list, key = { "f" + it.id }) { friend ->
                            val row: @Composable () -> Unit = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(MaterialTheme.shapes.medium)
                                        .clickable { onOpenPerson(friend) }
                                        .heightIn(min = 56.dp)
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                ) {
                                    Avatar(friend.name, friend.avatarUrl, size = 48.dp)
                                    Column(Modifier.weight(1f)) {
                                        Text(friend.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("@${friend.username}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (recipeTab) SlidingRow(slide, row) else row()
                        }
                    }
                }
            }
        }
    }

    if (pickingShowcase) {
        ShowcasePicker(
            recipes = photoRecipes,
            posts = photoPosts,
            initial = pickedRecipes.mapNotNull { it.rid?.let { id -> "r:$id" } } + picked.map { "p:${it.id}" },
            onSave = { keys ->
                pickingShowcase = false
                scope.launch {
                    try {
                        val recipeTitles = photoRecipes.associate { it.id to it.title }
                        val chosenRecipes = keys.filter { it.startsWith("r:") }.mapNotNull { k ->
                            k.removePrefix("r:").toLongOrNull()?.let { id -> recipeTitles[id]?.let { id to it } }
                        }
                        viewModel.saveShowcase(keys.filter { it.startsWith("p:") }.map { it.removePrefix("p:") }, chosenRecipes)
                    } catch (e: SocialException) {
                        snackbar.showSnackbar(getString(Res.string.social_error_failed))
                    }
                }
            },
            onDismiss = { pickingShowcase = false },
        )
    }
    recipes?.firstOrNull { it.localId == openRecipe }?.let { recipe ->
        val key = "${recipe.owner.id}/${recipe.localId}"
        SharedRecipeSheet(
            title = recipe.title,
            recipe = recipe.recipe,
            photoUrl = recipe.photoUrl,
            saving = key in viewModel.saving,
            saved = key in viewModel.savedKeys,
            onSave = { viewModel.save(recipe) },
            onDismiss = { openRecipe = null },
        )
    }
    if (photoOpen) {
        FullScreenPhoto(person?.avatarUrl, person?.name, avatarOrigin) { photoOpen = false }
    }
    if (removing && person != null) {
        AlertDialog(
            onDismissRequest = { removing = false },
            title = { Text(stringResource(Res.string.friend_remove_title, person.name)) },
            text = { Text(stringResource(Res.string.friend_remove_body)) },
            confirmButton = {
                TextButton(onClick = {
                    removing = false
                    viewModel.removeFriend(person)
                }) { Text(stringResource(Res.string.friend_remove)) }
            },
            dismissButton = { TextButton(onClick = { removing = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}


/** Pick up to 3 of your recipe photos and Feed photos for your profile page (none picked = the latest Feed photos). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ShowcasePicker(
    recipes: List<io.github.stableboy1.cookbook.data.RecipeSummary>,
    posts: List<FeedPost>,
    initial: List<String>,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var chosen by remember { mutableStateOf(initial) }
    @Composable
    fun Tile(key: String, title: String, content: @Composable () -> Unit) {
        val index = chosen.indexOf(key)
        Box(
            Modifier
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.medium)
                .clickable {
                    chosen = when {
                        index >= 0 -> chosen - key
                        chosen.size < 3 -> chosen + key
                        else -> chosen
                    }
                },
        ) {
            content()
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = androidx.compose.ui.graphics.Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth()
                    .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.45f)).padding(horizontal = 6.dp, vertical = 3.dp),
            )
            if (index >= 0) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(6.dp).size(28.dp).clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.person_showcase_title), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(Res.string.person_showcase_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 460.dp),
            ) {
                if (recipes.isNotEmpty()) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(3) }) {
                        Text(stringResource(Res.string.person_showcase_my_recipes), style = MaterialTheme.typography.titleSmall)
                    }
                    gridItems(recipes, key = { "r:${it.id}" }) { recipe ->
                        Tile("r:${recipe.id}", recipe.title) {
                            io.github.stableboy1.cookbook.ui.components.RecipeImage(recipe.photoPath, contentDescription = recipe.title, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
                if (posts.isNotEmpty()) {
                    item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(3) }) {
                        Text(stringResource(Res.string.person_showcase_my_posts), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
                    }
                    gridItems(posts, key = { "p:${it.id}" }) { post ->
                        Tile("p:${post.id}", post.title) {
                            ShimmerImage(model = post.photoUrl, contentDescription = post.title, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                OutlinedButton(onClick = { onSave(emptyList()) }, shape = MaterialTheme.shapes.large, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(stringResource(Res.string.person_showcase_latest))
                }
                Button(onClick = { onSave(chosen) }, shape = MaterialTheme.shapes.large, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                    Text(stringResource(Res.string.save))
                }
            }
        }
    }
}
