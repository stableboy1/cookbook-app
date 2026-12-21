package io.github.stableboy1.cookbook.ui.social

import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import io.github.stableboy1.cookbook.resources.undo
import io.github.stableboy1.cookbook.resources.comment_deleted
import androidx.compose.material3.Surface
import io.github.stableboy1.cookbook.ui.components.TappablePhoto
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.platform.rememberPhotoPicker
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.comment_delete
import io.github.stableboy1.cookbook.resources.comment_heart
import io.github.stableboy1.cookbook.resources.comment_placeholder
import io.github.stableboy1.cookbook.resources.comment_reply
import io.github.stableboy1.cookbook.resources.comment_reply_cancel
import io.github.stableboy1.cookbook.resources.comment_reply_placeholder
import io.github.stableboy1.cookbook.resources.comment_replying_to
import io.github.stableboy1.cookbook.resources.comment_send
import io.github.stableboy1.cookbook.resources.comment_unheart
import io.github.stableboy1.cookbook.resources.comments_empty
import io.github.stableboy1.cookbook.resources.comments_title
import io.github.stableboy1.cookbook.resources.made_it_badge
import io.github.stableboy1.cookbook.resources.made_it_hint
import io.github.stableboy1.cookbook.resources.made_it_without_photo
import io.github.stableboy1.cookbook.resources.photo_from_gallery
import io.github.stableboy1.cookbook.resources.photo_take
import io.github.stableboy1.cookbook.resources.post_made_it
import io.github.stableboy1.cookbook.social.Comment
import io.github.stableboy1.cookbook.social.FeedPost
import io.github.stableboy1.cookbook.social.Profile
import io.github.stableboy1.cookbook.ui.components.Avatar
import io.github.stableboy1.cookbook.ui.components.ShimmerImage
import io.github.stableboy1.cookbook.ui.components.YumButton
import org.jetbrains.compose.resources.stringResource

/**
 * Comments on a post, oldest first, with a field to add one. "I made this" adds your photo of
 * the dish (camera or gallery) with the text as its caption. You can remove your own comments,
 * and any comment on your own post.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CommentsSheet(post: FeedPost, viewModel: FeedViewModel, onDismiss: () -> Unit) {
    var text by rememberSaveable(post.id) { mutableStateOf("") }
    var madeIt by rememberSaveable(post.id) { mutableStateOf(false) }
    var replyToId by rememberSaveable(post.id) { mutableStateOf<String?>(null) }
    var person by remember { mutableStateOf<Profile?>(null) }
    val friends by viewModel.friends.collectAsStateWithLifecycle()
    val replyTo = post.comments.firstOrNull { it.id == replyToId }
    val picker = rememberPhotoPicker(
        onPhoto = { path -> viewModel.comment(post, text, path, onDone = { text = ""; madeIt = false }) },
        onError = {},
    )
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Res.string.comments_title, post.title), style = MaterialTheme.typography.titleLarge)
            LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 480.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val comments = post.comments.filterNot { it.id in viewModel.hiddenComments || it.parentId in viewModel.hiddenComments }
                if (comments.isEmpty()) {
                    item { Text(stringResource(Res.string.comments_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                // Replies sit under the comment they answer, oldest first.
                val replies = comments.filter { it.parentId != null }.groupBy { it.parentId }
                comments.filter { it.parentId == null }.forEach { comment ->
                    item(key = comment.id) {
                        CommentRow(
                            comment = comment,
                            onDelete = { viewModel.deleteComment(comment) },
                            onHeart = { viewModel.toggleCommentHeart(comment) },
                            onReply = { replyToId = comment.id },
                            onPerson = { if (!comment.mine) person = comment.author },
                            modifier = Modifier.animateItem(),
                        )
                    }
                    items(replies[comment.id].orEmpty(), key = { it.id }) { reply ->
                        CommentRow(
                            comment = reply,
                            onDelete = { viewModel.deleteComment(reply) },
                            onHeart = { viewModel.toggleCommentHeart(reply) },
                            onReply = { replyToId = reply.id },
                            onPerson = { if (!reply.mine) person = reply.author },
                            modifier = Modifier.animateItem().padding(start = 46.dp),
                        )
                    }
                }
            }
            // A snackbar would sit behind this sheet, so Undo has its own bar.
            AnimatedVisibility(visible = viewModel.undoComment != null) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 4.dp)) {
                        Text(stringResource(Res.string.comment_deleted), modifier = Modifier.weight(1f))
                        TextButton(onClick = viewModel::undoDeleteComment) {
                            Text(stringResource(Res.string.undo), color = MaterialTheme.colorScheme.inversePrimary)
                        }
                    }
                }
            }
            if (madeIt) {
                Text(stringResource(Res.string.made_it_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = picker::takePicture, enabled = !viewModel.sending, shape = MaterialTheme.shapes.large, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null)
                        Text(stringResource(Res.string.photo_take), modifier = Modifier.padding(start = 6.dp))
                    }
                    OutlinedButton(onClick = picker::pickFromGallery, enabled = !viewModel.sending, shape = MaterialTheme.shapes.large, modifier = Modifier.weight(1f).heightIn(min = 52.dp)) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null)
                        Text(stringResource(Res.string.photo_from_gallery), modifier = Modifier.padding(start = 6.dp))
                    }
                }
                // No photo needed: post "I made this" with just the text (or nothing at all).
                Button(
                    onClick = { viewModel.comment(post, text, madeIt = true) { text = ""; madeIt = false } },
                    enabled = !viewModel.sending,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Filled.Restaurant, contentDescription = null)
                    Text(stringResource(Res.string.made_it_without_photo), modifier = Modifier.padding(start = 8.dp))
                }
            } else {
                OutlinedButton(onClick = { madeIt = true }, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Icon(Icons.Filled.Restaurant, contentDescription = null)
                    Text(stringResource(Res.string.post_made_it), modifier = Modifier.padding(start = 8.dp))
                }
            }
            AnimatedVisibility(visible = replyTo != null) {
                InputChip(
                    selected = true,
                    onClick = { replyToId = null },
                    label = { Text(stringResource(Res.string.comment_replying_to, replyTo?.author?.name.orEmpty())) },
                    trailingIcon = { Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.comment_reply_cancel), modifier = Modifier.size(18.dp)) },
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 16.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(1000) },
                    placeholder = { Text(stringResource(if (replyTo != null) Res.string.comment_reply_placeholder else Res.string.comment_placeholder)) },
                    shape = MaterialTheme.shapes.extraLarge,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.weight(1f),
                )
                if (viewModel.sending) {
                    CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 2.dp)
                } else {
                    IconButton(
                        onClick = {
                            viewModel.comment(post, text, replyTo = replyTo) {
                                text = ""
                                replyToId = null
                            }
                        },
                        enabled = text.isNotBlank(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(Res.string.comment_send), tint = LocalAccent.current)
                    }
                }
            }
        }
    }
    person?.let { p ->
        PersonDialog(
            person = p,
            friends = friends,
            onAdd = {
                viewModel.addFriend(p)
                person = null
            },
            onDismiss = { person = null },
        )
    }
}

@Composable
private fun CommentRow(
    comment: Comment,
    onDelete: () -> Unit,
    onHeart: () -> Unit,
    onReply: () -> Unit,
    onPerson: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier) {
        // Tap a picture or name to see who it is (and add them as a friend).
        Avatar(comment.author.name, comment.author.avatarUrl, size = 36.dp, modifier = Modifier.clip(CircleShape).clickable(onClick = onPerson))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    comment.author.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.clickable(onClick = onPerson),
                )
                if (comment.madeIt) {
                    Text(
                        "  🍳 " + stringResource(Res.string.made_it_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalAccent.current,
                    )
                }
                Text("  · " + timeAgo(comment.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (comment.photoUrl != null) {
                TappablePhoto(
                    model = comment.photoUrl,
                    contentDescription = null,
                    corner = 16.dp,
                    modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(MaterialTheme.shapes.medium),
                )
            }
            if (comment.body.isNotBlank()) Text(comment.body, style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                YumButton(
                    liked = comment.heartedByMe,
                    count = comment.hearts,
                    onClick = onHeart,
                    contentDescription = stringResource(if (comment.heartedByMe) Res.string.comment_unheart else Res.string.comment_heart),
                    size = 18.dp,
                    modifier = Modifier.heightIn(min = 36.dp),
                )
                TextButton(onClick = onReply, modifier = Modifier.heightIn(min = 36.dp)) {
                    Text(stringResource(Res.string.comment_reply), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        if (comment.canDelete) {
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.comment_delete), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
