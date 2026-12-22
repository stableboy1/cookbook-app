package io.github.stableboy1.cookbook.ui.share

import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import io.github.stableboy1.cookbook.resources.feed_photo_post
import io.github.stableboy1.cookbook.resources.share_friends_all
import io.github.stableboy1.cookbook.resources.share_friends_hint
import io.github.stableboy1.cookbook.resources.share_friends_send_to
import io.github.stableboy1.cookbook.resources.share_other_app
import io.github.stableboy1.cookbook.resources.share_other_app_hint
import io.github.stableboy1.cookbook.resources.share_title
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.platform.shareJpeg
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.feed_sign_in
import io.github.stableboy1.cookbook.resources.share_friends_button
import io.github.stableboy1.cookbook.resources.share_friends_caption
import io.github.stableboy1.cookbook.resources.share_friends_none
import io.github.stableboy1.cookbook.resources.share_friends_signed_out
import io.github.stableboy1.cookbook.resources.share_include_photo
import io.github.stableboy1.cookbook.social.Account
import io.github.stableboy1.cookbook.social.toPostRecipe
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.social.SocialService
import io.github.stableboy1.cookbook.ui.components.Avatar
import io.github.stableboy1.cookbook.ui.components.SwitchRow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Share a recipe: tap who gets it, all friends (your Feed) and/or some friends (in a chat).
 * Nobody is chosen beforehand, so a recipe for one friend never ends up on the Feed by accident;
 * only "New post" on the Feed starts with all friends ([startWithFeed]).
 * [onOtherApp] leads to WhatsApp, mail and the like. [onDone] gets null when it worked, or the exception.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareToFriendsSheet(
    recipe: Recipe,
    social: SocialService,
    onSignIn: () -> Unit,
    onDone: (SocialException?) -> Unit,
    onDismiss: () -> Unit,
    startWithFeed: Boolean = false,
    onOtherApp: (() -> Unit)? = null,
) {
    val account by social.account.collectAsState()
    val friends by social.friends.collectAsState()
    var toFeed by rememberSaveable { mutableStateOf(startWithFeed) }
    var includePhoto by rememberSaveable { mutableStateOf(true) }
    var caption by rememberSaveable { mutableStateOf("") }
    val chosen = remember { mutableStateListOf<String>() }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = { if (!busy) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            Modifier.navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(Res.string.share_title, recipe.title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            if (account !is Account.SignedIn) {
                Text(
                    stringResource(Res.string.share_friends_signed_out),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(20.dp),
                )
                Button(
                    onClick = onSignIn,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().heightIn(min = 56.dp),
                ) { Text(stringResource(Res.string.feed_sign_in)) }
                return@Column
            }
            Text(
                stringResource(if (friends.friends.isEmpty()) Res.string.share_friends_none else Res.string.share_friends_hint),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                item {
                    Receiver(stringResource(Res.string.share_friends_all), toFeed, onClick = { toFeed = !toFeed }) {
                        Box(
                            Modifier.size(60.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Outlined.DynamicFeed, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(28.dp)) }
                    }
                }
                items(friends.friends, key = { it.id }) { friend ->
                    val checked = friend.id in chosen
                    Receiver(friend.name, checked, onClick = { if (checked) chosen.remove(friend.id) else chosen.add(friend.id) }) {
                        Avatar(friend.name, friend.avatarUrl, size = 60.dp)
                    }
                }
            }
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(500) },
                label = { Text(stringResource(Res.string.share_friends_caption)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
            )
            if (recipe.photoPath != null) {
                SwitchRow(
                    title = stringResource(Res.string.share_include_photo),
                    subtitle = null,
                    checked = includePhoto,
                    onCheckedChange = { includePhoto = it },
                    icon = Icons.Outlined.Image,
                )
            }
            val receivers = friends.friends.filter { it.id in chosen }
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        val error = try {
                            val photo = if (includePhoto) recipe.photoPath?.let { shareJpeg(it) } else null
                            social.share(
                                title = recipe.title,
                                recipe = recipe.toPostRecipe(),
                                photoJpeg = photo,
                                caption = caption,
                                toFeed = toFeed,
                                to = receivers,
                            )
                            null
                        } catch (e: SocialException) {
                            e
                        }
                        busy = false
                        onDone(error)
                    }
                },
                enabled = !busy && (toFeed || receivers.isNotEmpty()),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().heightIn(min = 56.dp),
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    // The button says who gets it.
                    Text(
                        when {
                            toFeed && receivers.isEmpty() -> stringResource(Res.string.feed_photo_post)
                            !toFeed && receivers.size == 1 -> stringResource(Res.string.share_friends_send_to, receivers.first().name)
                            else -> stringResource(Res.string.share_friends_button)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (onOtherApp != null) OtherAppRow(onOtherApp)
        }
    }
}

/** A round picture with a name; a ring and a tick when chosen. */
@Composable
private fun Receiver(name: String, chosen: Boolean, onClick: () -> Unit, picture: @Composable () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(88.dp)
            .clip(MaterialTheme.shapes.medium)
            .toggleable(value = chosen, role = Role.Checkbox, onValueChange = { onClick() })
            .padding(vertical = 8.dp),
    ) {
        Box {
            Box(
                Modifier
                    .border(3.dp, if (chosen) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                    .padding(6.dp),
            ) { picture() }
            if (chosen) {
                Box(
                    Modifier.align(Alignment.BottomEnd).size(26.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp)) }
            }
        }
        Text(
            name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
        )
    }
}

/** "Another app": the recipe as text, picture or file for WhatsApp, mail and so on. */
@Composable
private fun OtherAppRow(onClick: () -> Unit) {
    HorizontalDivider(Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp))
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 10.dp),
    ) {
        Icon(Icons.Outlined.Share, contentDescription = null, tint = LocalAccent.current)
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.share_other_app), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(Res.string.share_other_app_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
