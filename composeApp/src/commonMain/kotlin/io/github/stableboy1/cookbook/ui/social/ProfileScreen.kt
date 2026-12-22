package io.github.stableboy1.cookbook.ui.social

import io.github.stableboy1.cookbook.ui.report.showError
import androidx.compose.foundation.layout.Arrangement
import io.github.stableboy1.cookbook.ui.components.readableWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.stableboy1.cookbook.platform.rememberPhotoPicker
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.account_delete
import io.github.stableboy1.cookbook.resources.account_delete_body
import io.github.stableboy1.cookbook.resources.account_delete_title
import io.github.stableboy1.cookbook.resources.back
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.photo_error
import io.github.stableboy1.cookbook.resources.photo_from_gallery
import io.github.stableboy1.cookbook.resources.photo_take
import io.github.stableboy1.cookbook.resources.profile_photo_hint
import io.github.stableboy1.cookbook.resources.profile_title
import io.github.stableboy1.cookbook.resources.save
import io.github.stableboy1.cookbook.resources.sign_out
import io.github.stableboy1.cookbook.social.Account
import io.github.stableboy1.cookbook.social.SocialService
import io.github.stableboy1.cookbook.resources.profile_bio
import io.github.stableboy1.cookbook.resources.person_showcase
import io.github.stableboy1.cookbook.resources.person_showcase_pick
import io.github.stableboy1.cookbook.resources.profile_showcase_hint
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.draw.clip
import io.github.stableboy1.cookbook.resources.profile_bio_hint
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import io.github.stableboy1.cookbook.ui.components.Avatar
import io.github.stableboy1.cookbook.ui.edit.PhotoCropDialog
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

/** Your profile: picture, name, username; sign out or delete the account. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(viewModel: SocialViewModel, onBack: () -> Unit) {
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
    // Signed out or deleted: nothing to show here any more.
    val me = (account as? Account.SignedIn)?.profile
    LaunchedEffect(account) { if (account is Account.SignedOut) onBack() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.profile_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        if (me == null) return@Scaffold
        var username by rememberSaveable(me.id) { mutableStateOf(me.username) }
        var displayName by rememberSaveable(me.id) { mutableStateOf(me.displayName) }
        var bio by rememberSaveable(me.id) { mutableStateOf(me.bio) }
        var confirmDelete by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val picker = rememberPhotoPicker(
            onPhoto = viewModel::onPhotoPicked,
            onError = { scope.launch { snackbar.showSnackbar(getString(Res.string.photo_error)) } },
        )
        viewModel.adjustingPhoto?.let { path ->
            PhotoCropDialog(
                path = path,
                onDone = { viewModel.onPhotoFramed(it, forNewAccount = false) },
                onCancel = { viewModel.onPhotoFramed(null, forNewAccount = false) },
                frameRatio = 1f,
                round = true,
                hint = Res.string.profile_photo_hint,
            )
        }

        Column(
            Modifier.padding(padding).fillMaxSize().readableWidth().imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(me.name, me.avatarUrl, size = 112.dp, modifier = Modifier.align(Alignment.CenterHorizontally))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                OutlinedButton(onClick = picker::takePicture, enabled = !viewModel.busy, shape = MaterialTheme.shapes.large) {
                    Icon(Icons.Outlined.CameraAlt, contentDescription = null)
                    Text(stringResource(Res.string.photo_take), modifier = Modifier.padding(start = 8.dp))
                }
                OutlinedButton(onClick = picker::pickFromGallery, enabled = !viewModel.busy, shape = MaterialTheme.shapes.large) {
                    Icon(Icons.Outlined.Photo, contentDescription = null)
                    Text(stringResource(Res.string.photo_from_gallery), modifier = Modifier.padding(start = 8.dp))
                }
            }
            DisplayNameField(displayName) { displayName = it }
            UsernameField(username, imeAction = ImeAction.Next, onDone = {}) { username = it }
            // A short line friends see on your profile page.
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.replace('\n', ' ').take(SocialService.MAX_BIO) },
                label = { Text(stringResource(Res.string.profile_bio)) },
                placeholder = { Text(stringResource(Res.string.profile_bio_hint)) },
                supportingText = { Text("${bio.length}/${SocialService.MAX_BIO}") },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
            BusyButton(Res.string.save, viewModel.busy) { viewModel.saveProfile(username, displayName, bio) }

            // Showcase: the 3 dishes friends see first on your page (saved right away).
            val feed by viewModel.social.feed.collectAsState()
            val photoRecipes by viewModel.photoRecipes.collectAsState(initial = emptyList())
            val myPhotoPosts = feed.orEmpty().filter { it.author.id == me.id && it.sentTo == null && it.photoUrl != null }
            val pickedPosts = me.showcase.mapNotNull { id -> myPhotoPosts.firstOrNull { it.id == id } }
            val shown: List<Pair<String, String?>> =
                if (me.showcaseRecipes.isEmpty() && pickedPosts.isEmpty()) myPhotoPosts.take(3).map { it.title to it.photoUrl }
                else (me.showcaseRecipes.map { it.title to it.photo } + pickedPosts.map { it.title to it.photoUrl }).take(3)
            var pickingShowcase by remember { mutableStateOf(false) }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.person_showcase), style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(Res.string.profile_showcase_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = { pickingShowcase = true }, enabled = !viewModel.busy, shape = MaterialTheme.shapes.large) {
                    Text(stringResource(Res.string.person_showcase_pick))
                }
            }
            if (shown.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    shown.forEach { (title, photo) ->
                        coil3.compose.AsyncImage(
                            model = photo,
                            contentDescription = title,
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.weight(1f).aspectRatio(1f).clip(MaterialTheme.shapes.medium),
                        )
                    }
                    repeat(3 - shown.size) { Box(Modifier.weight(1f)) }
                }
            }
            if (pickingShowcase) {
                ShowcasePicker(
                    recipes = photoRecipes,
                    posts = myPhotoPosts,
                    initial = me.showcaseRecipes.mapNotNull { it.rid?.let { id -> "r:$id" } } + pickedPosts.map { "p:${it.id}" },
                    onSave = { keys -> pickingShowcase = false; viewModel.saveShowcase(keys) },
                    onDismiss = { pickingShowcase = false },
                )
            }

            OutlinedButton(
                onClick = viewModel::signOut,
                enabled = !viewModel.busy,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 24.dp),
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Text(stringResource(Res.string.sign_out), modifier = Modifier.padding(start = 8.dp))
            }
            TextButton(
                onClick = { confirmDelete = true },
                enabled = !viewModel.busy,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 24.dp),
            ) {
                Text(stringResource(Res.string.account_delete), color = MaterialTheme.colorScheme.error)
            }
        }

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text(stringResource(Res.string.account_delete_title)) },
                text = { Text(stringResource(Res.string.account_delete_body)) },
                confirmButton = {
                    TextButton(onClick = {
                        confirmDelete = false
                        viewModel.deleteAccount()
                    }) { Text(stringResource(Res.string.account_delete), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(Res.string.cancel)) } },
            )
        }
    }
}
