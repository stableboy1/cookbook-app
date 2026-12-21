package io.github.stableboy1.cookbook.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.notif_comment
import io.github.stableboy1.cookbook.resources.notif_comment_heart
import io.github.stableboy1.cookbook.resources.notif_friend_accepted
import io.github.stableboy1.cookbook.resources.notif_friend_request
import io.github.stableboy1.cookbook.resources.notif_like
import io.github.stableboy1.cookbook.resources.notif_made_it
import io.github.stableboy1.cookbook.resources.notif_message
import io.github.stableboy1.cookbook.resources.notif_post
import io.github.stableboy1.cookbook.resources.notif_recipe_fallback
import io.github.stableboy1.cookbook.resources.notif_reply
import io.github.stableboy1.cookbook.resources.notif_share
import io.github.stableboy1.cookbook.resources.notifications_clear
import io.github.stableboy1.cookbook.resources.notifications_empty
import io.github.stableboy1.cookbook.resources.notifications_title
import io.github.stableboy1.cookbook.resources.person_accept
import io.github.stableboy1.cookbook.resources.person_add
import io.github.stableboy1.cookbook.resources.person_friends
import io.github.stableboy1.cookbook.resources.person_requested
import io.github.stableboy1.cookbook.social.AppNotification
import io.github.stableboy1.cookbook.social.FeedPost
import io.github.stableboy1.cookbook.social.FriendsState
import io.github.stableboy1.cookbook.social.Profile
import io.github.stableboy1.cookbook.ui.components.Avatar
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/** What a notification says, e.g. "Anna liked “Pancakes”". */
@Composable
private fun notificationText(n: AppNotification, posts: List<FeedPost>): String {
    val who = n.actor.name
    val title = posts.firstOrNull { it.id == n.postId }?.title ?: stringResource(Res.string.notif_recipe_fallback)
    return when (n.kind) {
        "like" -> stringResource(Res.string.notif_like, who, title)
        "comment" -> stringResource(Res.string.notif_comment, who, title)
        "reply" -> stringResource(Res.string.notif_reply, who)
        "made_it" -> stringResource(Res.string.notif_made_it, who, title)
        "comment_heart" -> stringResource(Res.string.notif_comment_heart, who)
        "friend_request" -> stringResource(Res.string.notif_friend_request, who)
        "friend_accepted" -> stringResource(Res.string.notif_friend_accepted, who)
        "post" -> stringResource(Res.string.notif_post, who, title)
        "share" -> stringResource(Res.string.notif_share, who, title)
        "message" -> stringResource(Res.string.notif_message, who)
        else -> who
    }
}

/** Likes, comments, friend requests and shares, newest first. Unread ones have a dot. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotificationsSheet(
    notifications: List<AppNotification>,
    posts: List<FeedPost>,
    onOpen: (AppNotification) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.notifications_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = LocalAccent.current,
                    modifier = Modifier.weight(1f),
                )
                if (notifications.isNotEmpty()) TextButton(onClick = onClear) { Text(stringResource(Res.string.notifications_clear)) }
            }
            if (notifications.isEmpty()) {
                Text(
                    stringResource(Res.string.notifications_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
                items(notifications, key = { it.id }) { n ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpen(n) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    ) {
                        Avatar(n.actor.name, n.actor.avatarUrl, size = 40.dp)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(notificationText(n, posts), style = MaterialTheme.typography.bodyLarge)
                            Text(timeAgo(n.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!n.read) Box(Modifier.size(10.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                    }
                }
            }
        }
    }
}

/**
 * Someone's name tapped in the comments: their picture and name, and "Add friend".
 * Messages stay for friends only, so there is no message button here.
 */
@Composable
internal fun PersonDialog(person: Profile, friends: FriendsState, onAdd: () -> Unit, onDismiss: () -> Unit) {
    val isFriend = friends.friends.any { it.id == person.id }
    val requested = friends.outgoing.any { it.id == person.id }
    val asksYou = friends.incoming.any { it.id == person.id }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Avatar(person.name, person.avatarUrl, size = 72.dp) },
        title = { Text(person.name) },
        text = {
            Text(
                "@${person.username}",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        },
        confirmButton = {
            when {
                isFriend -> OutlinedButton(onClick = onDismiss, enabled = false) { Text(stringResource(Res.string.person_friends)) }
                requested -> OutlinedButton(onClick = onDismiss, enabled = false) { Text(stringResource(Res.string.person_requested)) }
                else -> Button(onClick = onAdd) {
                    Text(stringResource(if (asksYou) Res.string.person_accept else Res.string.person_add))
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
