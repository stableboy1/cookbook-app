package io.github.stableboy1.cookbook.ui.social

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.MarkEmailUnread
import io.github.stableboy1.cookbook.resources.account_repeat_password
import io.github.stableboy1.cookbook.resources.password_mismatch
import io.github.stableboy1.cookbook.resources.confirm_title
import io.github.stableboy1.cookbook.resources.confirm_body
import io.github.stableboy1.cookbook.resources.confirm_code_hint
import io.github.stableboy1.cookbook.resources.confirm_code
import io.github.stableboy1.cookbook.resources.confirm_button
import io.github.stableboy1.cookbook.resources.confirm_tapped_link
import io.github.stableboy1.cookbook.resources.confirm_spam
import io.github.stableboy1.cookbook.resources.confirm_resend
import io.github.stableboy1.cookbook.resources.confirm_other_email
import io.github.stableboy1.cookbook.resources.confirm_have_code
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import io.github.jan.supabase.compose.auth.composable.rememberSignInWithGoogle
import io.github.stableboy1.cookbook.resources.account_google
import io.github.stableboy1.cookbook.resources.account_or
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import io.github.stableboy1.cookbook.platform.rememberPhotoPicker
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.account_create
import io.github.stableboy1.cookbook.resources.account_email
import io.github.stableboy1.cookbook.resources.account_forgot_password
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.password_reset_save
import io.github.stableboy1.cookbook.resources.password_reset_code
import io.github.stableboy1.cookbook.resources.password_reset_code_sent
import io.github.stableboy1.cookbook.resources.password_reset_title
import io.github.stableboy1.cookbook.resources.account_password
import io.github.stableboy1.cookbook.resources.account_password_hint
import io.github.stableboy1.cookbook.resources.account_photo_add
import io.github.stableboy1.cookbook.resources.account_sign_in
import io.github.stableboy1.cookbook.resources.account_signed_out_hint
import io.github.stableboy1.cookbook.resources.account_show_password
import io.github.stableboy1.cookbook.resources.account_display_name
import io.github.stableboy1.cookbook.resources.account_username
import io.github.stableboy1.cookbook.resources.account_username_hint
import io.github.stableboy1.cookbook.resources.photo_error
import io.github.stableboy1.cookbook.resources.profile_photo_hint
import io.github.stableboy1.cookbook.ui.edit.PhotoCropDialog
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.StringResource
import io.github.stableboy1.cookbook.resources.account_new_password
import io.github.stableboy1.cookbook.resources.password_forgot_hint
import io.github.stableboy1.cookbook.resources.password_send_code
import io.github.stableboy1.cookbook.resources.password_too_short
import org.jetbrains.compose.resources.stringResource

/** Signed out: one screen with two chips, Create account (default) and Sign in. */
@Composable
internal fun SignInForms(viewModel: SocialViewModel) {
    val mode by viewModel.social.signInMode.collectAsState()
    if (mode == null && viewModel.pendingSignUp == null) {
        SocialWelcome(onCreate = { viewModel.social.signInMode.value = true }, onSignIn = { viewModel.social.signInMode.value = false })
        return
    }
    var creating by rememberSaveable(mode) { mutableStateOf(mode != false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var repeat by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var displayName by rememberSaveable { mutableStateOf("") }
    var photoError by rememberSaveable { mutableStateOf(false) }

    val picker = rememberPhotoPicker(onPhoto = viewModel::onPhotoPicked, onError = { photoError = true })
    viewModel.adjustingPhoto?.let { path ->
        PhotoCropDialog(
            path = path,
            onDone = { viewModel.onPhotoFramed(it, forNewAccount = true) },
            onCancel = { viewModel.onPhotoFramed(null, forNewAccount = true) },
            frameRatio = 1f,
            round = true,
            hint = Res.string.profile_photo_hint,
        )
    }

    val passwordsMatch = password == repeat
    var showMismatch by rememberSaveable { mutableStateOf(false) }
    val submit = {
        if (creating) {
            showMismatch = !passwordsMatch
            if (password.length >= MIN_PASSWORD_LENGTH && passwordsMatch) viewModel.signUp(email, password, username, displayName)
        } else {
            viewModel.signIn(email, password)
        }
    }
    var askResetEmail by rememberSaveable { mutableStateOf(false) }

    viewModel.pendingSignUp?.let { pending ->
        ConfirmEmailPanel(
            email = pending.email,
            busy = viewModel.busy,
            onCode = viewModel::confirmCode,
            needsPassword = pending.password.isEmpty(),
            onTappedLink = viewModel::signInAfterLink,
            onResend = viewModel::resendConfirmation,
            onOtherEmail = { viewModel.setPending(null) },
        )
        return
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            stringResource(Res.string.account_signed_out_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (viewModel.social.googleEnabled) {
            val google = viewModel.social.composeAuth.rememberSignInWithGoogle(
                onResult = viewModel::googleResult,
                fallback = { viewModel.social.signInWithGoogleRedirect() },
            )
            OutlinedButton(
                onClick = { google.startFlow() },
                enabled = !viewModel.busy,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text("G", style = MaterialTheme.typography.titleLarge, color = LocalAccent.current)
                Text(stringResource(Res.string.account_google), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp))
            }
            Text(stringResource(Res.string.account_or), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip(Res.string.account_create, creating) { creating = true }
            ModeChip(Res.string.account_sign_in, !creating) { creating = false }
        }
        if (creating) {
            // Optional profile picture: tap the circle.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.clip(MaterialTheme.shapes.large).clickable(onClick = picker::pickFromGallery).padding(4.dp),
            ) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(72.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        val photo = viewModel.newAccountPhoto
                        if (photo != null) {
                            AsyncImage(model = photo, contentDescription = null, modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Outlined.AddAPhoto, contentDescription = null, tint = LocalAccent.current)
                        }
                    }
                }
                Text(stringResource(Res.string.account_photo_add), style = MaterialTheme.typography.titleMedium)
            }
            if (photoError) Text(stringResource(Res.string.photo_error), color = MaterialTheme.colorScheme.error)
            DisplayNameField(displayName) { displayName = it }
            UsernameField(username) { username = it }
        }
        OutlinedTextField(
            value = email,
            onValueChange = { email = it.trim() },
            label = { Text(stringResource(Res.string.account_email)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        PasswordField(
            password,
            supporting = if (creating) Res.string.account_password_hint else null,
            onDone = { submit() },
            imeAction = if (creating) ImeAction.Next else ImeAction.Done,
        ) { password = it }
        if (creating) {
            // Typed twice, so a typo can't lock you out of your new account.
            val mismatch = repeat.isNotEmpty() && (showMismatch || repeat.length >= password.length) && !passwordsMatch
            PasswordField(
                repeat,
                supporting = null,
                label = Res.string.account_repeat_password,
                error = if (mismatch) Res.string.password_mismatch else null,
                onDone = { submit() },
            ) { repeat = it; showMismatch = false }
        }
        BusyButton(if (creating) Res.string.account_create else Res.string.account_sign_in, viewModel.busy) { submit() }
        if (!creating) {
            TextButton(
                // Always available: without an email yet, ask for it first.
                onClick = { if (email.contains('@')) viewModel.resetPassword(email) else askResetEmail = true },
                enabled = !viewModel.busy,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(stringResource(Res.string.account_forgot_password)) }
            TextButton(
                onClick = { viewModel.enterCode(email, password) },
                enabled = !viewModel.busy,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text(stringResource(Res.string.confirm_have_code)) }
        }
    }
    if (askResetEmail) {
        ForgotPasswordDialog(
            initial = email,
            busy = viewModel.busy,
            onSend = { address ->
                email = address
                askResetEmail = false
                viewModel.resetPassword(address)
            },
            onDismiss = { askResetEmail = false },
        )
    }
    viewModel.resetEmail?.let { sentTo ->
        ResetPasswordDialog(
            email = sentTo,
            busy = viewModel.busy,
            onSave = viewModel::finishReset,
            onDismiss = { viewModel.resetEmail = null },
        )
    }
}

/** "Forgot password?" part one, when no email was typed yet. */
@Composable
private fun ForgotPasswordDialog(initial: String, busy: Boolean, onSend: (String) -> Unit, onDismiss: () -> Unit) {
    var address by rememberSaveable { mutableStateOf(initial) }
    val valid = address.contains('@') && address.substringAfter('@').contains('.')
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.account_forgot_password)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.password_forgot_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.trim() },
                    label = { Text(stringResource(Res.string.account_email)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (valid) onSend(address) }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            io.github.stableboy1.cookbook.ui.components.TextButton(onClick = { onSend(address) }, enabled = valid && !busy) {
                Text(stringResource(Res.string.password_send_code))
            }
        },
        dismissButton = { io.github.stableboy1.cookbook.ui.components.TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

/** "Forgot password?" part two: the 6-digit code from the mail, and a new password. */
@Composable
private fun ResetPasswordDialog(email: String, busy: Boolean, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var newPassword by rememberSaveable { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.password_reset_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.password_reset_code_sent, email), color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = code,
                    onValueChange = { v -> code = v.filter { it.isDigit() }.take(10) },
                    label = { Text(stringResource(Res.string.password_reset_code)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth(),
                )
                PasswordField(
                    newPassword,
                    supporting = Res.string.account_password_hint,
                    label = Res.string.account_new_password,
                    onDone = { if (code.length >= 6 && newPassword.length >= MIN_PASSWORD_LENGTH) onSave(code, newPassword) },
                ) { newPassword = it }
            }
        },
        confirmButton = {
            io.github.stableboy1.cookbook.ui.components.TextButton(
                onClick = { onSave(code, newPassword) },
                enabled = !busy && code.length >= 6 && newPassword.length >= MIN_PASSWORD_LENGTH,
            ) { Text(stringResource(Res.string.password_reset_save)) }
        },
        dismissButton = { io.github.stableboy1.cookbook.ui.components.TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}

@Composable
private fun ModeChip(label: StringResource, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(label), style = MaterialTheme.typography.titleSmall) },
        shape = MaterialTheme.shapes.extraLarge,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.heightIn(min = 48.dp),
    )
}

@Composable
internal fun DisplayNameField(value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(40)) },
        label = { Text(stringResource(Res.string.account_display_name)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
internal fun UsernameField(
    value: String,
    imeAction: ImeAction = ImeAction.Next,
    onDone: () -> Unit = {},
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        // Only what a username may hold: lowercase letters, digits, dot and underscore.
        onValueChange = { input -> onChange(input.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '_' }.take(20)) },
        label = { Text(stringResource(Res.string.account_username)) },
        prefix = { Text("@") },
        supportingText = { Text(stringResource(Res.string.account_username_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrectEnabled = false, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PasswordField(
    value: String,
    supporting: StringResource?,
    onDone: () -> Unit,
    label: StringResource = Res.string.account_password,
    checkLength: Boolean = supporting != null,
    error: StringResource? = null,
    imeAction: ImeAction = ImeAction.Done,
    onChange: (String) -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    // Too short: say so right away (red), not only after tapping the button.
    val tooShort = checkLength && value.isNotEmpty() && value.length < MIN_PASSWORD_LENGTH
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(stringResource(label)) },
        isError = tooShort || error != null,
        supportingText = when {
            error != null -> { { Text(stringResource(error)) } }
            tooShort -> { { Text(stringResource(Res.string.password_too_short, MIN_PASSWORD_LENGTH - value.length)) } }
            supporting != null -> { { Text(stringResource(supporting)) } }
            else -> null
        },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    if (visible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = stringResource(Res.string.account_show_password),
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

internal const val MIN_PASSWORD_LENGTH = 8

/**
 * After "Create account" when the email must be confirmed: the mail's button opens Yummi
 * signed in (Android). Or type the code from the mail (any device, also the iPhone web app).
 */
@Composable
private fun ConfirmEmailPanel(
    email: String,
    busy: Boolean,
    needsPassword: Boolean,
    onCode: (String) -> Unit,
    onTappedLink: (String) -> Unit,
    onResend: () -> Unit,
    onOtherEmail: () -> Unit,
) {
    var code by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val ready = code.length >= 6
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(Icons.Outlined.MarkEmailUnread, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.padding(top = 8.dp).size(48.dp))
        Text(stringResource(Res.string.confirm_title), style = MaterialTheme.typography.headlineSmall)
        Text(stringResource(Res.string.confirm_body, email), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(Res.string.confirm_code_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = code,
            onValueChange = { v -> code = v.filter { it.isDigit() }.take(10) },
            label = { Text(stringResource(Res.string.confirm_code)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (ready) onCode(code) }),
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onCode(code) },
            enabled = ready && !busy,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
            } else {
                Text(stringResource(Res.string.confirm_button), style = MaterialTheme.typography.titleMedium)
            }
        }
        // After a restart the app no longer knows the password: ask for it for "I tapped the link".
        if (needsPassword) {
            PasswordField(password, supporting = null, onDone = { if (password.isNotEmpty()) onTappedLink(password) }) { password = it }
        }
        OutlinedButton(
            onClick = { onTappedLink(password) },
            enabled = !busy && (!needsPassword || password.isNotEmpty()),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        ) { Text(stringResource(Res.string.confirm_tapped_link)) }
        Text(stringResource(Res.string.confirm_spam), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onResend, enabled = !busy) { Text(stringResource(Res.string.confirm_resend)) }
            TextButton(onClick = onOtherEmail, enabled = !busy) { Text(stringResource(Res.string.confirm_other_email)) }
        }
    }
}

/** Big green button that shows a spinner while the server works. */
@Composable
internal fun BusyButton(label: StringResource, busy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !busy,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) {
        if (busy) {
            CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
        } else {
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
        }
    }
}
