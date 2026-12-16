package io.github.stableboy1.cookbook.ui.share

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import io.github.stableboy1.cookbook.resources.share_friends_feed
import io.github.stableboy1.cookbook.resources.share_friends_feed_hint
import io.github.stableboy1.cookbook.resources.share_friends_none
import io.github.stableboy1.cookbook.resources.share_friends_signed_out
import io.github.stableboy1.cookbook.resources.share_friends_title
import io.github.stableboy1.cookbook.resources.share_friends_to
import io.github.stableboy1.cookbook.resources.share_include_photo
import io.github.stableboy1.cookbook.social.Account
import io.github.stableboy1.cookbook.social.PostIngredient
import io.github.stableboy1.cookbook.social.PostRecipe
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.social.SocialService
import io.github.stableboy1.cookbook.ui.components.Avatar
import io.github.stableboy1.cookbook.ui.components.SwitchRow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Share a recipe inside the app: on your Feed (all friends) and/or straight to some friends.
 * [onDone] gets null when it worked, or the exception.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareToFriendsSheet(
    recipe: Recipe,
    social: SocialService,
    onSignIn: () -> Unit,
    onDone: (SocialException?) -> Unit,
    onDismiss: () -> Unit,
) {
    val account by social.account.collectAsState()
    val friends by social.friends.collectAsState()
    var toFeed by rememberSaveable { mutableStateOf(true) }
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
                stringResource(Res.string.share_friends_title, recipe.title),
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
            SwitchRow(
                title = stringResource(Res.string.share_friends_feed),
                subtitle = stringResource(Res.string.share_friends_feed_hint),
                checked = toFeed,
                onCheckedChange = { toFeed = it },
                icon = Icons.Filled.DynamicFeed,
            )
            if (recipe.photoPath != null) {
                SwitchRow(
                    title = stringResource(Res.string.share_include_photo),
                    subtitle = null,
                    checked = includePhoto,
                    onCheckedChange = { includePhoto = it },
                    icon = Icons.Filled.Image,
                )
            }
            Text(
                stringResource(Res.string.share_friends_to),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp),
            )
            if (friends.friends.isEmpty()) {
                Text(
                    stringResource(Res.string.share_friends_none),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
            friends.friends.forEach { friend ->
                val checked = friend.id in chosen
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (checked) chosen.remove(friend.id) else chosen.add(friend.id) }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Avatar(friend.name, friend.avatarUrl, size = 36.dp)
                    Text(friend.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Checkbox(checked = checked, onCheckedChange = { if (it) chosen.add(friend.id) else chosen.remove(friend.id) })
                }
            }
            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(500) },
                label = { Text(stringResource(Res.string.share_friends_caption)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
            )
            Button(
                onClick = {
                    busy = true
                    scope.launch {
                        val error = try {
                            val photo = if (includePhoto) recipe.photoPath?.let { shareJpeg(it) } else null
                            social.share(
                                title = recipe.title,
                                recipe = PostRecipe(
                                    ingredients = recipe.ingredients.map { PostIngredient(it.quantity, it.unit, it.name) },
                                    steps = recipe.steps,
                                    notes = recipe.notes,
                                    tags = recipe.tags,
                                ),
                                photoJpeg = photo,
                                caption = caption,
                                toFeed = toFeed,
                                to = friends.friends.filter { it.id in chosen },
                            )
                            null
                        } catch (e: SocialException) {
                            e
                        }
                        busy = false
                        onDone(error)
                    }
                },
                enabled = !busy && (toFeed || chosen.isNotEmpty()),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().heightIn(min = 56.dp),
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(stringResource(Res.string.share_friends_button), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
