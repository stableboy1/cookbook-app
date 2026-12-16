package io.github.stableboy1.cookbook.ui.social

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.platform.PhotoStorage
import io.github.stableboy1.cookbook.platform.avatarJpeg
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.account_deleted
import io.github.stableboy1.cookbook.resources.password_reset_sent
import io.github.stableboy1.cookbook.resources.profile_saved
import io.github.stableboy1.cookbook.resources.social_error_email_invalid
import io.github.stableboy1.cookbook.resources.social_error_email_taken
import io.github.stableboy1.cookbook.resources.social_error_failed
import io.github.stableboy1.cookbook.resources.social_error_connection
import io.github.stableboy1.cookbook.resources.social_error_photo
import io.github.stableboy1.cookbook.resources.social_error_username_invalid
import io.github.stableboy1.cookbook.resources.social_error_username_taken
import io.github.stableboy1.cookbook.resources.social_error_weak_password
import io.github.stableboy1.cookbook.resources.social_error_wrong_login
import io.github.stableboy1.cookbook.social.Profile
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.social.SocialProblem
import io.github.stableboy1.cookbook.social.SocialService
import io.github.jan.supabase.compose.auth.composable.NativeSignInResult
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

@OptIn(FlowPreview::class)
/** Shared by the Friends and Profile screens: runs server calls and reports what happened. */
class SocialViewModel(val social: SocialService, private val photos: PhotoStorage) : ViewModel() {
    val account = social.account
    val friends = social.friends

    /** A server call is running (buttons show a spinner and ignore taps). */
    var busy by mutableStateOf(false)
        private set

    /** A message, with an optional technical detail added after it. */
    data class Message(val text: StringResource, val detail: String? = null)

    private val _messages = Channel<Message>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    // ---- Search ----
    var query by mutableStateOf("")
        private set
    var results by mutableStateOf<List<Profile>>(emptyList())
        private set
    private val queryFlow = MutableStateFlow("")

    /** Photo picked for the profile, waiting to be framed. */
    var adjustingPhoto by mutableStateOf<String?>(null)
        private set

    /** Framed photo chosen while creating an account (uploaded once the account exists). */
    var newAccountPhoto by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            queryFlow.debounce(350).collect { q ->
                results = runCatching { social.search(q) }.getOrElse { emptyList() }
            }
        }
    }

    fun search(value: String) {
        query = value
        queryFlow.value = value
        if (value.trim().length < 2) results = emptyList()
    }

    fun refresh() {
        viewModelScope.launch { runCatching { social.refreshFriends() } }
    }

    // ---- Account ----

    fun signUp(email: String, password: String, username: String, displayName: String) = launchCall {
        social.signUp(email, password, username, displayName)
        newAccountPhoto?.let { path ->
            uploadAvatar(path)
            newAccountPhoto = null
        }
    }

    fun googleResult(result: NativeSignInResult) {
        val problem = when (result) {
            NativeSignInResult.Success, NativeSignInResult.ClosedByUser -> return
            is NativeSignInResult.NetworkError -> SocialProblem.NO_CONNECTION
            is NativeSignInResult.Error -> SocialProblem.FAILED
        }
        val detail = (result as? NativeSignInResult.Error)?.message?.take(160)
        println("CookbookSocial: Google sign-in: $result")
        viewModelScope.launch { _messages.send(Message(problem.message(), detail)) }
    }

    fun signIn(email: String, password: String) = launchCall { social.signIn(email, password) }

    fun resetPassword(email: String) = launchCall {
        social.sendPasswordReset(email)
        _messages.send(Message(Res.string.password_reset_sent))
    }

    fun createProfile(username: String, displayName: String) = launchCall { social.createProfile(username, displayName) }

    fun saveProfile(username: String, displayName: String) = launchCall {
        social.updateProfile(username, displayName)
        _messages.send(Message(Res.string.profile_saved))
    }

    fun signOut() = launchCall { social.signOut() }

    fun deleteAccount() = launchCall {
        social.deleteAccount()
        _messages.send(Message(Res.string.account_deleted))
    }

    // ---- Profile picture: pick → frame (round) → upload ----

    fun onPhotoPicked(path: String) {
        adjustingPhoto = path
    }

    /** [framed] is the framed copy, or null when framing was cancelled. */
    fun onPhotoFramed(framed: String?, forNewAccount: Boolean) {
        val original = adjustingPhoto ?: return
        adjustingPhoto = null
        viewModelScope.launch { if (framed != null && framed != original) photos.delete(original) }
        val path = framed ?: original
        if (forNewAccount) {
            newAccountPhoto?.let { old -> viewModelScope.launch { photos.delete(old) } }
            newAccountPhoto = path
        } else {
            launchCall { uploadAvatar(path) }
        }
    }

    private suspend fun uploadAvatar(path: String) {
        try {
            val jpeg = avatarJpeg(path)
            if (jpeg == null) {
                _messages.send(Message(Res.string.social_error_photo))
            } else {
                social.setAvatar(jpeg)
            }
        } finally {
            photos.delete(path)
        }
    }

    // ---- Friends ----

    fun add(profile: Profile) = launchCall { social.sendRequest(profile) }

    fun setShareRecipes(on: Boolean) = launchCall { social.setShareRecipes(on) }

    fun accept(profile: Profile) = launchCall { social.accept(profile) }

    fun remove(profile: Profile) = launchCall { social.remove(profile) }

    private fun launchCall(block: suspend () -> Unit) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            try {
                block()
            } catch (e: SocialException) {
                _messages.send(Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            } finally {
                busy = false
            }
        }
    }

}

fun SocialProblem.message(): StringResource = when (this) {
    SocialProblem.NO_CONNECTION -> Res.string.social_error_connection
    SocialProblem.WRONG_LOGIN -> Res.string.social_error_wrong_login
    SocialProblem.EMAIL_TAKEN -> Res.string.social_error_email_taken
    SocialProblem.USERNAME_TAKEN -> Res.string.social_error_username_taken
    SocialProblem.USERNAME_INVALID -> Res.string.social_error_username_invalid
    SocialProblem.WEAK_PASSWORD -> Res.string.social_error_weak_password
    SocialProblem.EMAIL_INVALID -> Res.string.social_error_email_invalid
    SocialProblem.FAILED -> Res.string.social_error_failed
}
