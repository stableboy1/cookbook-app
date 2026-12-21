package io.github.stableboy1.cookbook.ui.social

import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.platform.PhotoStorage
import io.github.stableboy1.cookbook.platform.avatarJpeg
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.account_deleted
import io.github.stableboy1.cookbook.resources.password_reset_done
import io.github.stableboy1.cookbook.resources.social_error_code_invalid
import io.github.stableboy1.cookbook.resources.profile_saved
import io.github.stableboy1.cookbook.resources.social_error_email_invalid
import io.github.stableboy1.cookbook.resources.social_error_email_taken
import io.github.stableboy1.cookbook.resources.social_error_failed
import io.github.stableboy1.cookbook.resources.social_error_email_not_confirmed
import io.github.stableboy1.cookbook.resources.confirm_sent_again
import io.github.stableboy1.cookbook.resources.confirm_email_first
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import io.github.stableboy1.cookbook.resources.social_error_too_many_tries
import io.github.stableboy1.cookbook.resources.social_error_signed_out
import io.github.stableboy1.cookbook.resources.social_error_not_allowed
import io.github.stableboy1.cookbook.resources.social_error_server
import io.github.stableboy1.cookbook.resources.social_error_google_not_set_up
import io.github.stableboy1.cookbook.resources.social_error_connection
import io.github.stableboy1.cookbook.resources.social_error_photo
import io.github.stableboy1.cookbook.resources.social_error_username_invalid
import io.github.stableboy1.cookbook.resources.social_error_username_taken
import io.github.stableboy1.cookbook.resources.social_error_weak_password
import io.github.stableboy1.cookbook.resources.social_error_wrong_login
import io.github.stableboy1.cookbook.social.Profile
import io.github.stableboy1.cookbook.social.Account
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.social.SocialProblem
import io.github.stableboy1.cookbook.social.SocialService
import io.github.jan.supabase.compose.auth.composable.NativeSignInResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** Shared by the Friends and Profile screens: runs server calls and reports what happened. */
class SocialViewModel(
    val social: SocialService,
    private val photos: PhotoStorage,
    private val repository: io.github.stableboy1.cookbook.data.RecipeRepository? = null,
) : ViewModel() {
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
    /** Still looking: "nobody found" waits until the answer is in. */
    var searching by mutableStateOf(false)
        private set
    /** Why the last search didn't work (e.g. no internet), or null. */
    var searchProblem by mutableStateOf<StringResource?>(null)
        private set
    private var searchJob: Job? = null

    /** Photo picked for the profile, waiting to be framed. */
    var adjustingPhoto by mutableStateOf<String?>(null)
        private set

    /** Framed photo chosen while creating an account (uploaded once the account exists). */
    var newAccountPhoto by mutableStateOf<String?>(null)
        private set

    fun search(value: String) {
        query = value
        searchJob?.cancel()
        if (value.trim().length < 2) {
            results = emptyList()
            searching = false
            searchProblem = null
            return
        }
        searching = true
        searchJob = viewModelScope.launch {
            delay(350)
            try {
                results = social.search(value)
                searchProblem = null
            } catch (e: SocialException) {
                results = emptyList()
                searchProblem = e.problem.message()
            }
            searching = false
        }
    }

    /** The last refresh failed for lack of internet (shown as a calm banner). */
    var offline by mutableStateOf(false)
        private set

    fun refresh() {
        viewModelScope.launch {
            offline = try {
                social.refreshFriends()
                false
            } catch (e: SocialException) {
                e.problem == SocialProblem.NO_CONNECTION
            }
        }
    }

    // ---- Account ----

    /** Your own recipes that have a photo, newest first: candidates for your showcase. */
    val photoRecipes: kotlinx.coroutines.flow.Flow<List<io.github.stableboy1.cookbook.data.RecipeSummary>> =
        repository?.observeRecipes(io.github.stableboy1.cookbook.data.RecipeFilter(), io.github.stableboy1.cookbook.data.RecipeSort.NEWEST_FIRST)
            ?.map { list -> list.filter { it.photoPath != null } }
            ?: kotlinx.coroutines.flow.flowOf(emptyList())

    /** Saves the showcase picked in [ShowcasePicker] (keys "r:<recipe id>" and "p:<post id>"). */
    fun saveShowcase(keys: List<String>) = launchCall {
        val recipes = photoRecipes.first()
        val byId = recipes.associateBy { it.id }
        val chosenRecipes = keys.filter { it.startsWith("r:") }.mapNotNull { k ->
            k.removePrefix("r:").toLongOrNull()?.let { byId[it] }?.let { it.id to it.title }
        }
        social.setShowcase(keys.filter { it.startsWith("p:") }.map { it.removePrefix("p:") }, chosenRecipes) { rid ->
            byId[rid]?.photoPath?.let { io.github.stableboy1.cookbook.platform.avatarJpeg(it) }
        }
    }

    /** A new account waiting for its email to be confirmed (the password stays in memory only). */
    data class PendingSignUp(val email: String, val password: String)

    var pendingSignUp by mutableStateOf<PendingSignUp?>(null)
        private set

    /** Shows or closes the "check your mail" screen; the email is kept on this device until confirmed. */
    fun setPending(pending: PendingSignUp?) {
        pendingSignUp = pending
        viewModelScope.launch { repository?.setPendingSignUpEmail(pending?.email.orEmpty()) }
    }

    /** Sign in tab: "Got a code from the mail?" */
    fun enterCode(email: String, password: String) {
        if (!email.contains('@')) {
            viewModelScope.launch { _messages.send(Message(Res.string.confirm_email_first)) }
            return
        }
        setPending(PendingSignUp(email.trim(), password))
    }

    fun signUp(email: String, password: String, username: String, displayName: String) = launchCall {
        if (social.signUp(email, password, username, displayName)) {
            uploadNewAccountPhoto()
        } else {
            setPending(PendingSignUp(email.trim(), password))
        }
    }

    /** The code from the confirmation mail. */
    fun confirmCode(code: String) {
        val pending = pendingSignUp ?: return
        launchCall { social.confirmSignUp(pending.email, code) }
    }

    /** "I tapped the link": the email is confirmed now, so the password signs in. */
    fun signInAfterLink(password: String) {
        val pending = pendingSignUp ?: return
        launchCall { social.signIn(pending.email, password.ifEmpty { pending.password }) }
    }

    fun resendConfirmation() {
        val pending = pendingSignUp ?: return
        launchCall {
            social.resendConfirmation(pending.email)
            _messages.send(Message(Res.string.confirm_sent_again))
        }
    }

    private suspend fun uploadNewAccountPhoto() {
        newAccountPhoto?.let { path ->
            newAccountPhoto = null
            uploadAvatar(path)
        }
    }

    fun googleResult(result: NativeSignInResult) {
        val problem = when (result) {
            NativeSignInResult.Success, NativeSignInResult.ClosedByUser -> return
            is NativeSignInResult.NetworkError -> SocialProblem.NO_CONNECTION
            is NativeSignInResult.Error -> googleProblem(result.message)
        }
        val detail = (result as? NativeSignInResult.Error)?.message?.take(160)
        println("CookbookSocial: Google sign-in: $result")
        viewModelScope.launch { _messages.send(Message(problem.message(), detail)) }
    }

    fun signIn(email: String, password: String) = launchCall {
        try {
            social.signIn(email, password)
        } catch (e: SocialException) {
            // Not confirmed yet: show the "check your mail" screen (code, link, send again).
            if (e.problem != SocialProblem.EMAIL_NOT_CONFIRMED) throw e
            setPending(PendingSignUp(email.trim(), password))
        }
    }

    /** The email a reset code was sent to (shows the "enter the code" dialog), or null. */
    var resetEmail by mutableStateOf<String?>(null)

    fun resetPassword(email: String) = launchCall {
        social.sendPasswordReset(email)
        resetEmail = email
    }

    fun finishReset(code: String, newPassword: String) {
        val email = resetEmail ?: return
        launchCall {
            social.resetPasswordWithCode(email, code, newPassword)
            resetEmail = null
            _messages.send(Message(Res.string.password_reset_done))
        }
    }

    fun createProfile(username: String, displayName: String) = launchCall { social.createProfile(username, displayName) }

    fun saveProfile(username: String, displayName: String, bio: String? = null) = launchCall {
        social.updateProfile(username, displayName, bio)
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


    // Last in the class on purpose: these read properties declared above (pendingSignUp,
    // newAccountPhoto), and the account flow answers at once. An init block above them crashed.
    init {
        // Back after a restart (e.g. the phone closed the app while you read the mail): the code screen again.
        viewModelScope.launch {
            val email = repository?.observePendingSignUpEmail()?.first().orEmpty()
            if (email.isNotEmpty() && pendingSignUp == null && social.account.value !is Account.SignedIn) {
                pendingSignUp = PendingSignUp(email, "")
            }
        }
        // Signed in (also by the mail's link or code): the waiting screen goes, the picture goes up.
        viewModelScope.launch {
            account.collect { state ->
                if (state is Account.SignedIn) {
                    if (pendingSignUp != null) setPending(null)
                    try {
                        uploadNewAccountPhoto()
                    } catch (e: SocialException) {
                        _messages.send(Message(e.problem.message()))
                    }
                }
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
    SocialProblem.EMAIL_NOT_CONFIRMED -> Res.string.social_error_email_not_confirmed
    SocialProblem.TOO_MANY_TRIES -> Res.string.social_error_too_many_tries
    SocialProblem.SIGNED_OUT -> Res.string.social_error_signed_out
    SocialProblem.NOT_ALLOWED -> Res.string.social_error_not_allowed
    SocialProblem.SERVER_TROUBLE -> Res.string.social_error_server
    SocialProblem.GOOGLE_NOT_SET_UP -> Res.string.social_error_google_not_set_up
    SocialProblem.CODE_INVALID -> Res.string.social_error_code_invalid
    SocialProblem.FAILED -> Res.string.social_error_failed
}

/** Google's errors are technical; the common ones get a plain explanation. */
internal fun googleProblem(message: String?): SocialProblem {
    val m = message.orEmpty().lowercase()
    return when {
        "network" in m || "timeout" in m -> SocialProblem.NO_CONNECTION
        // No Google account on the phone, or one that isn't allowed while sign-in is in testing.
        "no credential" in m || "nocredential" in m || "developer console" in m || "access_denied" in m ||
            "10:" in m || "16:" in m -> SocialProblem.GOOGLE_NOT_SET_UP
        else -> SocialProblem.FAILED
    }
}
