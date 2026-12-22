package io.github.stableboy1.cookbook.social

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.compose.auth.ComposeAuth
import io.github.jan.supabase.compose.auth.composeAuth
import io.github.jan.supabase.compose.auth.googleNativeLogin
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.parseFragmentAndImportSession
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.stableboy1.cookbook.platform.PushDevice
import io.github.stableboy1.cookbook.platform.webRedirectUrl
import io.github.stableboy1.cookbook.BuildChannel
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.github.jan.supabase.postgrest.query.Order
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.time.ExperimentalTime

@Serializable
data class Profile(
    val id: String,
    val username: String,
    @SerialName("display_name") val displayName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("share_recipes") val shareRecipes: Boolean = false,
    /** A short line about yourself, shown on your profile page. */
    val bio: String = "",
    /** Up to 3 of your Feed posts (ids) picked for your profile page; empty = the latest 3. */
    val showcase: List<String> = emptyList(),
    /** Up to 3 of your own recipe photos picked for your profile page (shown before the Feed posts). */
    @SerialName("showcase_recipes") val showcaseRecipes: List<ShowcaseRecipe> = emptyList(),
) {
    /** The display name, or the username when there is none. */
    val name: String get() = displayName.ifBlank { username }
}

/** A recipe on someone's profile page: its title and a square photo. [rid] = the owner's own recipe id. */
@Serializable
data class ShowcaseRecipe(val title: String, val photo: String, val rid: Long? = null)

@Serializable
private data class Friendship(
    val requester: String,
    val addressee: String,
    val status: String = "pending",
)

data class FriendsState(
    val friends: List<Profile> = emptyList(),
    /** Requests waiting for your answer. */
    val incoming: List<Profile> = emptyList(),
    /** Requests you sent that aren't answered yet. */
    val outgoing: List<Profile> = emptyList(),
    /** Friends of your friends you aren't connected with yet, most shared friends first. */
    val suggestions: List<Profile> = emptyList(),
)

@Serializable
private data class IdRow(val id: String)

@Serializable
private data class PathRow(val path: String)

@Serializable
private data class AisleRow(val name: String, val aisle: String)

@Serializable
private data class SuggestionRow(val id: String, val mutual: Int = 0)

sealed interface Account {
    /** Still reading the saved sign-in. */
    data object Loading : Account
    data object SignedOut : Account
    /** Signed in, but no username yet (e.g. sign-up was interrupted). */
    data class NeedsProfile(val userId: String) : Account
    data class SignedIn(val profile: Profile) : Account
}

/** What went wrong, in terms the screens can explain. */
enum class SocialProblem {
    NO_CONNECTION, WRONG_LOGIN, EMAIL_TAKEN, USERNAME_TAKEN, USERNAME_INVALID, WEAK_PASSWORD, EMAIL_INVALID,
    EMAIL_NOT_CONFIRMED, TOO_MANY_TRIES, SIGNED_OUT, NOT_ALLOWED, SERVER_TROUBLE, GOOGLE_NOT_SET_UP, CODE_INVALID, FAILED,
}

class SocialException(
    val problem: SocialProblem,
    cause: Throwable? = null,
    /** Short technical reason, shown with "Something went wrong" so problems can be reported. */
    val detail: String? = cause?.let { "${it::class.simpleName}: ${it.message?.lineSequence()?.firstOrNull()?.take(160)}" },
) : Exception(problem.name, cause)

/**
 * Accounts and friends on the Supabase server. Your own cookbook never goes through here:
 * it stays on the phone.
 */
class SocialService {
    private val client = createSupabaseClient(SUPABASE_URL, SUPABASE_KEY) {
        httpEngine = socialHttpEngine()
        install(Auth) {
            // The confirmation mail's link comes back to the app as yummi://login (beta: yummibeta://login).
            scheme = AUTH_SCHEME
            host = AUTH_HOST
        }
        install(Postgrest)
        install(Storage)
        install(ComposeAuth) {
            if (GOOGLE_WEB_CLIENT_ID.isNotEmpty()) googleNativeLogin(serverClientId = GOOGLE_WEB_CLIENT_ID)
        }
    }

    /** Web app: Google sign-in through a page redirect; the session is read from the address when it comes back. */
    suspend fun signInWithGoogleRedirect() {
        client.auth.signInWith(Google, redirectUrl = webRedirectUrl())
    }

    /** For the "Continue with Google" button (Android's own account picker). */
    val composeAuth: ComposeAuth get() = client.composeAuth
    val googleEnabled: Boolean get() = GOOGLE_WEB_CLIENT_ID.isNotEmpty()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _account = MutableStateFlow<Account>(Account.Loading)
    val account: StateFlow<Account> = _account.asStateFlow()

    private val _friends = MutableStateFlow(FriendsState())
    val friends: StateFlow<FriendsState> = _friends.asStateFlow()

    private val _feed = MutableStateFlow<List<FeedPost>?>(null)
    /** Newest first; null until loaded. */
    val feed: StateFlow<List<FeedPost>?> = _feed.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    /** Newest first; [AppNotification.read] = seen in the list already. */
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatMessage>?>(null)
    /** Messages to and from you, newest first; null until loaded. */
    val messages: StateFlow<List<ChatMessage>?> = _messages.asStateFlow()

    init {
        scope.launch {
            client.auth.sessionStatus
                .map { status ->
                    when (status) {
                        is SessionStatus.Authenticated -> status.session.user?.id
                        is SessionStatus.Initializing -> ""
                        else -> null
                    }
                }
                .distinctUntilChanged()
                .collect { userId ->
                    when (userId) {
                        "" -> _account.value = Account.Loading
                        null -> {
                            _account.value = Account.SignedOut
                            _friends.value = FriendsState()
                            _feed.value = null
                            _messages.value = null
                            _notifications.value = emptyList()
                        }
                        else -> {
                            loadAccount(userId)
                            runCatching { refreshFriends() }
                            runCatching { refreshFeed() }
                            runCatching { refreshMessages() }
                            runCatching { refreshNotifications() }
                        }
                    }
                }
        }
    }

    private suspend fun loadAccount(userId: String) {
        val profile = runCatching {
            client.from("profiles").select { filter { eq("id", userId) } }.decodeSingleOrNull<Profile>()
        }.getOrElse {
            // Offline: keep what we showed before if it's the same account.
            (account.value as? Account.SignedIn)?.profile?.takeIf { it.id == userId }
        }
        // Right after sign-up this read can race with creating the profile: never go back
        // from "signed in" to "needs a profile" for the same account.
        val current = account.value
        // Confirmed by mail: make the profile with the username and name typed at sign-up.
        if (profile == null && current !is Account.SignedIn) {
            val meta = client.auth.currentUserOrNull()?.userMetadata
            val username = (meta?.get(META_USERNAME) as? kotlinx.serialization.json.JsonPrimitive)?.content
            val name = (meta?.get(META_NAME) as? kotlinx.serialization.json.JsonPrimitive)?.content.orEmpty()
            if (username != null && runCatching { createProfile(username, name) }.isSuccess) return
        }
        _account.value = when {
            profile != null -> Account.SignedIn(profile)
            current is Account.SignedIn && current.profile.id == userId -> current
            else -> Account.NeedsProfile(userId)
        }
    }

    /** The name Google gave, to prefill "Your name" after a Google sign-in. */
    fun suggestedName(): String {
        val meta = client.auth.currentUserOrNull()?.userMetadata ?: return ""
        return listOf("full_name", "name").firstNotNullOfOrNull { key ->
            (meta[key] as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf { it.isNotBlank() }
        }.orEmpty().take(40)
    }

    private fun myId(): String = client.auth.currentUserOrNull()?.id
        ?: throw SocialException(SocialProblem.FAILED, detail = "not signed in (${client.auth.sessionStatus.value::class.simpleName})")

    /** Right after signing up/in the session can still be settling; wait for it briefly. */
    private suspend fun awaitMyId(): String =
        withTimeoutOrNull(10_000) {
            client.auth.sessionStatus.first { it is SessionStatus.Authenticated }
        }.let { myId() }

    // ---- Account ----

    /**
     * Creates the account. Returns false when the server wants the email confirmed first:
     * then the mail has a link that opens the app signed in, and a code to type in instead.
     * The username and name travel with the account, so the profile is made once it's confirmed.
     */
    suspend fun signUp(email: String, password: String, username: String, displayName: String): Boolean = call {
        val clean = cleanUsername(username) ?: throw SocialException(SocialProblem.USERNAME_INVALID)
        if (password.length < MIN_PASSWORD) throw SocialException(SocialProblem.WEAK_PASSWORD)
        if (isUsernameTaken(clean)) throw SocialException(SocialProblem.USERNAME_TAKEN)
        client.auth.signUpWith(Email, redirectUrl = authRedirectUrl()) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject {
                put(META_USERNAME, clean)
                put(META_NAME, displayName.trim().take(40))
            }
        }
        if (client.auth.currentSessionOrNull() == null) return@call false
        awaitMyId()
        if ((account.value as? Account.SignedIn) == null) createProfile(clean, displayName)
        true
    }

    /** Signed-out screens: null = the welcome screen, true = Create account form, false = Sign in form (this session only). */
    val signInMode = MutableStateFlow<Boolean?>(null)

    /** Where the confirmation link goes: the Android app, or back to the web app. */
    private fun authRedirectUrl(): String? = webRedirectUrl() ?: "$AUTH_SCHEME://$AUTH_HOST"

    /** The 6-digit code from the confirmation mail: confirms the email and signs you in. */
    suspend fun confirmSignUp(email: String, code: String) = call {
        val token = code.filter { it.isDigit() }
        try {
            client.auth.verifyEmailOtp(type = OtpType.Email.EMAIL, email = email.trim(), token = token)
        } catch (e: RestException) {
            // Older servers only know the "signup" type for this code.
            client.auth.verifyEmailOtp(type = OtpType.Email.SIGNUP, email = email.trim(), token = token)
        }
        awaitMyId()
    }

    suspend fun resendConfirmation(email: String) = call {
        client.auth.resendEmail(OtpType.Email.SIGNUP, email.trim())
    }

    /**
     * The confirmation link opened the app (yummi://login#access_token=… or ?code=…): signs in with
     * it. Any website can open such a link, so it only counts while this phone waits for the mail of
     * [expectedEmail] and the link is for that address. Returns false otherwise.
     */
    @OptIn(io.github.jan.supabase.annotations.SupabaseInternal::class) // the same parser the library uses for its own links
    suspend fun signInFromLink(url: String, expectedEmail: String): Boolean {
        if (!url.startsWith("$AUTH_SCHEME://$AUTH_HOST") || expectedEmail.isBlank()) return false
        return runCatching {
            call {
                val fragment = url.substringAfter('#', "")
                val code = url.substringAfter('?', "").substringBefore('#').split('&')
                    .firstOrNull { it.startsWith("code=") }?.removePrefix("code=")
                when {
                    "access_token=" in fragment -> {
                        val token = fragment.substringAfter("access_token=").substringBefore('&')
                        if (!emailInToken(token).equals(expectedEmail.trim(), ignoreCase = true)) {
                            throw SocialException(SocialProblem.CODE_INVALID, detail = "link for another account")
                        }
                        client.auth.parseFragmentAndImportSession(fragment)
                        awaitMyId()
                    }
                    code != null -> client.auth.exchangeCodeForSession(code)
                    else -> throw SocialException(SocialProblem.CODE_INVALID, detail = fragment.substringAfter("error_code=", "").substringBefore('&').take(60))
                }
            }
        }.isSuccess
    }

    suspend fun signIn(email: String, password: String) = call {
        client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    /** For an account without a profile yet. */
    suspend fun createProfile(username: String, displayName: String) = call {
        val clean = cleanUsername(username) ?: throw SocialException(SocialProblem.USERNAME_INVALID)
        // Signed in with Google: start with the Google picture (you can change it later).
        val meta = client.auth.currentUserOrNull()?.userMetadata
        val googlePicture = (meta?.get("avatar_url") ?: meta?.get("picture"))
            ?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content }
            ?.takeIf { it.startsWith("https://") }
        val profile = Profile(id = myId(), username = clean, displayName = displayName.trim().take(40), avatarUrl = googlePicture)
        client.from("profiles").insert(profile)
        _account.value = Account.SignedIn(profile)
    }

    suspend fun updateProfile(username: String, displayName: String, bio: String? = null) = call {
        val clean = cleanUsername(username) ?: throw SocialException(SocialProblem.USERNAME_INVALID)
        val current = (account.value as? Account.SignedIn)?.profile ?: throw SocialException(SocialProblem.FAILED)
        if (clean != current.username && isUsernameTaken(clean)) throw SocialException(SocialProblem.USERNAME_TAKEN)
        val newBio = bio?.trim()?.replace(Regex("""\s+"""), " ")?.take(MAX_BIO) ?: current.bio
        val updated = current.copy(username = clean, displayName = displayName.trim().take(40), bio = newBio)
        client.from("profiles").update({
            set("username", updated.username)
            set("display_name", updated.displayName)
            // Only sent when it changed, so this also works before the server knows "bio".
            if (newBio != current.bio) set("bio", newBio)
        }) { filter { eq("id", current.id) } }
        _account.value = Account.SignedIn(updated)
    }

    /** [jpeg] is a small square picture (see avatarJpeg). */
    @OptIn(ExperimentalTime::class)
    suspend fun setAvatar(jpeg: ByteArray) = call {
        val current = (account.value as? Account.SignedIn)?.profile ?: throw SocialException(SocialProblem.FAILED)
        val bucket = client.storage.from(AVATARS)
        val old = bucket.list(current.id).map { "${current.id}/${it.name}" }
        val path = "${current.id}/avatar-${Clock.System.now().toEpochMilliseconds()}.jpg"
        bucket.upload(path, jpeg) { upsert = false }
        val url = bucket.publicUrl(path)
        client.from("profiles").update({ set("avatar_url", url) }) { filter { eq("id", current.id) } }
        if (old.isNotEmpty()) runCatching { bucket.delete(old) }
        _account.value = Account.SignedIn(current.copy(avatarUrl = url))
    }

    suspend fun sendPasswordReset(email: String) = call { client.auth.resetPasswordForEmail(email.trim()) }

    /**
     * Second half of "Forgot password?": the code from the reset mail signs you in,
     * then the new password is saved. (The mail template must show {{ .Token }}.)
     */
    suspend fun resetPasswordWithCode(email: String, code: String, newPassword: String) = call {
        if (newPassword.length < MIN_PASSWORD) throw SocialException(SocialProblem.WEAK_PASSWORD)
        client.auth.verifyEmailOtp(type = OtpType.Email.RECOVERY, email = email.trim(), token = code.filter { it.isDigit() })
        client.auth.updateUser { password = newPassword }
    }

    suspend fun signOut() = call {
        // This device stops getting your push notifications.
        pushToken?.let { token -> runCatching { unregisterPushDevice(token) } }
        client.auth.signOut()
    }

    // ---- Push notifications ----

    /** The device registered for push while signed in (forgotten on sign-out). */
    var pushToken: String? = null
        private set

    val isSignedIn: Boolean get() = client.auth.currentUserOrNull() != null

    suspend fun registerPushDevice(device: PushDevice, lang: String) = call {
        client.postgrest.rpc(
            "register_push_device",
            buildJsonObject {
                put("p_token", device.token)
                put("p_platform", device.platform)
                device.subscriptionJson?.let { put("p_subscription", Json.parseToJsonElement(it)) }
                put("p_lang", lang)
            },
        )
        pushToken = device.token
    }

    suspend fun unregisterPushDevice(token: String) = call {
        client.postgrest.rpc("unregister_push_device", buildJsonObject { put("p_token", token) })
        if (pushToken == token) pushToken = null
    }

    /** The server's public Web Push key (web app only). */
    suspend fun webPushKey(): String? = runCatching {
        withTimeoutOrNull(10_000) {
            HttpClient(socialHttpEngine()).use { http ->
                val json = http.get("$SUPABASE_URL/functions/v1/push").bodyAsText()
                Regex(""""vapidPublicKey"\s*:\s*"([A-Za-z0-9_-]+)"""").find(json)?.groupValues?.get(1)
            }
        }
    }.getOrNull()

    /** Shopping list: you moved [name] to [aisle]; counts towards the aisle everyone gets. */
    suspend fun voteAisle(name: String, aisle: String) = call {
        client.postgrest.rpc("vote_aisle", buildJsonObject { put("item", name.take(60)); put("choice", aisle) })
    }

    /** Item name → aisle, as agreed by Yummi users. */
    suspend fun sharedAisles(): Map<String, String> = call {
        client.postgrest.rpc("shared_aisles").decodeList<AisleRow>().associate { it.name to it.aisle }
    }

    /**
     * Removes all your photos, then your account (and with it your profile, friendships and all you
     * shared). Stops when photos can't be removed: without the account nobody could remove them later.
     */
    suspend fun deleteAccount() = call {
        val id = myId()
        removeFolder(POST_PHOTOS, id)
        removeFolder(RECIPE_PHOTOS, id)
        removeFolder(AVATARS, "$id/showcase")
        removeFolder(AVATARS, id)
        // Screenshots sent with "Report a problem" (their names don't start with your id).
        val screenshots = client.postgrest.rpc("my_report_screenshots").decodeList<PathRow>().map { it.path }
        if (screenshots.isNotEmpty()) client.storage.from(REPORTS).delete(screenshots)
        client.postgrest.rpc("delete_my_account")
        pushToken = null
        runCatching { client.auth.signOut() }
        _account.value = Account.SignedOut
    }

    /** Deletes every file in [folder] (not its subfolders). The server lists at most 100 at a time. */
    private suspend fun removeFolder(bucketName: String, folder: String) {
        val bucket = client.storage.from(bucketName)
        repeat(MAX_FOLDER_PAGES) {
            // Subfolders are in the list too, without an id.
            val files = bucket.list(folder).filter { it.id != null }.map { "$folder/${it.name}" }
            if (files.isEmpty()) return
            bucket.delete(files)
        }
    }

    private suspend fun isUsernameTaken(username: String): Boolean =
        !client.postgrest.rpc("username_available", buildJsonObject { put("name", username) }).decodeAs<Boolean>()

    // ---- Friends ----

    suspend fun refreshFriends() = call {
        val me = myId()
        val rows = client.from("friendships").select().decodeList<Friendship>()
        val suggested = runCatching {
            client.postgrest.rpc("friend_suggestions").decodeList<SuggestionRow>()
        }.onFailure { log(it) }.getOrDefault(emptyList())
        val otherIds = (rows.map { if (it.requester == me) it.addressee else it.requester } + suggested.map { it.id }).distinct()
        val profiles = if (otherIds.isEmpty()) {
            emptyMap()
        } else {
            client.from("profiles").select { filter { isIn("id", otherIds) } }.decodeList<Profile>().associateBy { it.id }
        }
        fun List<Friendship>.people(other: (Friendship) -> String) =
            mapNotNull { profiles[other(it)] }.sortedBy { it.name.lowercase() }
        _friends.value = FriendsState(
            friends = rows.filter { it.status == "accepted" }.people { if (it.requester == me) it.addressee else it.requester },
            incoming = rows.filter { it.status == "pending" && it.addressee == me }.people { it.requester },
            outgoing = rows.filter { it.status == "pending" && it.requester == me }.people { it.addressee },
            suggestions = suggested.mapNotNull { profiles[it.id] },
        )
    }

    /** Picks up to 3 of your Feed posts for your profile page (empty = the latest 3). */
    /**
     * Your showcase: up to 3 in all, recipes first. A recipe already on it keeps its photo; a new one
     * is uploaded ([jpegOf] makes the square photo). Photos no longer used are deleted.
     */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun setShowcase(
        postIds: List<String>,
        recipes: List<Pair<Long, String>> = emptyList(),
        jpegOf: suspend (Long) -> ByteArray? = { null },
    ) = call {
        val current = (account.value as? Account.SignedIn)?.profile ?: throw SocialException(SocialProblem.FAILED)
        val bucket = client.storage.from(AVATARS)
        val chosenRecipes = recipes.distinctBy { it.first }.take(3).mapNotNull { (rid, title) ->
            current.showcaseRecipes.firstOrNull { it.rid == rid }?.copy(title = title.take(80))
                ?: jpegOf(rid)?.let { jpeg ->
                    val path = "${current.id}/showcase/${Uuid.random()}.jpg"
                    bucket.upload(path, jpeg) { upsert = false }
                    ShowcaseRecipe(title.take(80), bucket.publicUrl(path), rid)
                }
        }
        val ids = postIds.distinct().take(3 - chosenRecipes.size)
        client.from("profiles").update({
            set("showcase", ids)
            set("showcase_recipes", Json.encodeToJsonElement(chosenRecipes))
        }) { filter { eq("id", current.id) } }
        _account.value = Account.SignedIn(current.copy(showcase = ids, showcaseRecipes = chosenRecipes))
        // Clean up photos of recipes taken off the showcase.
        val keep = chosenRecipes.map { it.photo.substringAfterLast('/') }.toSet()
        runCatching {
            val old = bucket.list("${current.id}/showcase").map { it.name }.filter { it.endsWith(".jpg") && it !in keep }
            if (old.isNotEmpty()) bucket.delete(old.map { "${current.id}/showcase/$it" })
        }
    }

    /** One person's profile (anyone signed in can look people up), or null. */
    suspend fun profile(id: String): Profile? = call {
        client.from("profiles").select { filter { eq("id", id) } }.decodeList<Profile>().firstOrNull()
    }

    /** The friends of [person] (only for yourself and your friends), A to Z. */
    suspend fun friendsOf(person: String): List<Profile> = call {
        val ids = client.postgrest.rpc("friends_of", buildJsonObject { put("person", person) })
            .decodeList<IdRow>().map { it.id }
        if (ids.isEmpty()) {
            emptyList()
        } else {
            client.from("profiles").select { filter { isIn("id", ids) } }.decodeList<Profile>().sortedBy { it.name.lowercase() }
        }
    }

    /** People whose username starts with [query] (not you). */
    suspend fun search(query: String): List<Profile> = call {
        val q = query.trim().removePrefix("@").lowercase().filter { it.isLetterOrDigit() || it == '.' || it == '_' }
        if (q.length < 2) return@call emptyList()
        val me = myId()
        client.from("profiles").select {
            filter { ilike("username", "$q%") }
            limit(20)
        }.decodeList<Profile>().filter { it.id != me }
    }

    suspend fun sendRequest(to: Profile) = call {
        val me = myId()
        // They already asked you: saying "Add" accepts.
        if (friends.value.incoming.any { it.id == to.id }) {
            accept(to)
            return@call
        }
        client.from("friendships").insert(Friendship(requester = me, addressee = to.id))
        refreshFriends()
    }

    suspend fun accept(from: Profile) = call {
        val me = myId()
        client.from("friendships").update({ set("status", "accepted") }) {
            filter {
                eq("requester", from.id)
                eq("addressee", me)
            }
        }
        refreshFriends()
    }

    /** Declines a request, cancels yours, or ends a friendship. */
    suspend fun remove(other: Profile) = call {
        val me = myId()
        client.from("friendships").delete {
            filter {
                or {
                    and {
                        eq("requester", me)
                        eq("addressee", other.id)
                    }
                    and {
                        eq("requester", other.id)
                        eq("addressee", me)
                    }
                }
            }
        }
        refreshFriends()
    }

    // ---- Posts: share to the Feed or to friends ----

    /**
     * Shares a recipe: on your Feed ([toFeed]) and/or straight to [to]. The photo ([photoJpeg])
     * is uploaded once and used by all of them.
     */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun share(
        title: String,
        recipe: PostRecipe,
        photoJpeg: ByteArray?,
        caption: String,
        toFeed: Boolean,
        to: List<Profile>,
    ) = call {
        val me = myId()
        if (!toFeed && to.isEmpty()) return@call
        val photoPath = photoJpeg?.let { jpeg ->
            val path = "$me/${Uuid.random()}.jpg"
            client.storage.from(POST_PHOTOS).upload(path, jpeg) { upsert = false }
            path
        }
        val rows = buildList {
            if (toFeed) add(null)
            to.forEach { add(it.id) }
        }.map { recipient ->
            NewPost(me, recipient, title.trim().take(200), recipe, photoPath, caption.trim().take(500))
        }
        client.from("posts").insert(rows)
        refreshFeed()
    }

    @OptIn(ExperimentalTime::class)
    suspend fun refreshFeed() = call {
        val me = myId()
        val rows = client.from("posts").select {
            order("created_at", Order.DESCENDING)
            limit(FEED_SIZE.toLong())
        }.decodeList<PostRow>()
        val postIds = rows.map { it.id }
        // Likes and comments are extras: the Feed still loads if they can't be read.
        val likes = if (postIds.isEmpty()) emptyList() else runCatching {
            client.from("post_likes").select { filter { isIn("post_id", postIds) } }.decodeList<LikeRow>()
        }.onFailure { log(it) }.getOrDefault(emptyList())
        val comments = if (postIds.isEmpty()) emptyList() else runCatching {
            client.from("post_comments").select {
                filter { isIn("post_id", postIds) }
                order("created_at", Order.ASCENDING)
            }.decodeList<CommentRow>()
        }.onFailure { log(it) }.getOrDefault(emptyList())
        val commentIds = comments.map { it.id }
        val hearts = if (commentIds.isEmpty()) emptyList() else runCatching {
            client.from("comment_likes").select { filter { isIn("comment_id", commentIds) } }.decodeList<CommentLikeRow>()
        }.onFailure { log(it) }.getOrDefault(emptyList())
        val heartsByComment = hearts.groupBy { it.commentId }
        val people = profiles(rows.flatMap { listOfNotNull(it.author, it.recipient) } + comments.map { it.author })
        val urls = signedUrls(POST_PHOTOS, rows.mapNotNull { it.photoPath } + comments.mapNotNull { it.photoPath })
        val likesByPost = likes.groupBy { it.postId }
        val commentsByPost = comments.groupBy { it.postId }
        _feed.value = rows.mapNotNull { row ->
            val author = people[row.author] ?: return@mapNotNull null
            val mine = row.author == me
            FeedPost(
                id = row.id,
                author = author,
                sentTo = row.recipient?.let { people[it] },
                title = row.title,
                recipe = row.recipe,
                photoPath = row.photoPath,
                photoUrl = row.photoPath?.let { urls[it] },
                caption = row.caption,
                createdAt = millis(row.createdAt),
                mine = mine,
                likes = likesByPost[row.id].orEmpty().size,
                likedByMe = likesByPost[row.id].orEmpty().any { it.userId == me },
                comments = commentsByPost[row.id].orEmpty().mapNotNull { c ->
                    Comment(
                        id = c.id,
                        postId = c.postId,
                        author = people[c.author] ?: return@mapNotNull null,
                        body = c.body,
                        photoPath = c.photoPath,
                        photoUrl = c.photoPath?.let { urls[it] },
                        madeIt = c.madeIt,
                        createdAt = millis(c.createdAt),
                        mine = c.author == me,
                        canDelete = c.author == me || mine,
                        parentId = c.parentId,
                        hearts = heartsByComment[c.id].orEmpty().size,
                        heartedByMe = heartsByComment[c.id].orEmpty().any { it.userId == me },
                    )
                },
            )
        }
    }

    private suspend fun profiles(ids: List<String>): Map<String, Profile> {
        val unique = ids.distinct()
        if (unique.isEmpty()) return emptyMap()
        return client.from("profiles").select { filter { isIn("id", unique) } }.decodeList<Profile>().associateBy { it.id }
    }

    /**
     * Temporary links (an hour) to private photos; missing ones are left out. Signed one by one:
     * in a batch, a single missing photo made the whole request fail, so no post showed a photo.
     */
    private suspend fun signedUrls(bucket: String, paths: List<String>): Map<String, String> = coroutineScope {
        paths.distinct().map { path ->
            async {
                runCatching { path to client.storage.from(bucket).createSignedUrl(path, 1.hours) }
                    .onFailure { if (it is kotlinx.coroutines.CancellationException) throw it else log(it) }
                    .getOrNull()
            }
        }.awaitAll().filterNotNull().toMap()
    }

    @OptIn(ExperimentalTime::class)
    private fun millis(timestamp: String): Long =
        runCatching { Instant.parse(timestamp).toEpochMilliseconds() }.getOrDefault(0L)

    private fun updatePost(id: String, change: (FeedPost) -> FeedPost) {
        _feed.value = _feed.value?.map { if (it.id == id) change(it) else it }
    }

    // ---- Likes and comments ----

    suspend fun toggleLike(post: FeedPost) = call {
        val me = myId()
        if (post.likedByMe) {
            client.from("post_likes").delete {
                filter {
                    eq("post_id", post.id)
                    eq("user_id", me)
                }
            }
            updatePost(post.id) { it.copy(likedByMe = false, likes = (it.likes - 1).coerceAtLeast(0)) }
        } else {
            client.from("post_likes").insert(NewLike(post.id))
            updatePost(post.id) { it.copy(likedByMe = true, likes = it.likes + 1) }
        }
    }

    /** A comment; with [madeIt] it's an "I made this" reply, with an optional photo. */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun comment(
        post: FeedPost,
        body: String,
        photoJpeg: ByteArray? = null,
        madeIt: Boolean = false,
        replyTo: Comment? = null,
    ) = call {
        val me = myId()
        val text = body.trim().take(1000)
        if (text.isEmpty() && photoJpeg == null && !madeIt) return@call
        val photoPath = photoJpeg?.let { jpeg ->
            "$me/${Uuid.random()}.jpg".also { client.storage.from(POST_PHOTOS).upload(it, jpeg) { upsert = false } }
        }
        try {
            // Replies stay one level deep: a reply to a reply answers the same comment.
            val parent = replyTo?.let { it.parentId ?: it.id }
            client.from("post_comments").insert(NewComment(post.id, text, photoPath, madeIt, parent))
        } catch (e: Exception) {
            photoPath?.let { runCatching { client.storage.from(POST_PHOTOS).delete(it) } }
            throw e
        }
        refreshFeed()
    }

    suspend fun toggleCommentHeart(comment: Comment) = call {
        val me = myId()
        if (comment.heartedByMe) {
            client.from("comment_likes").delete {
                filter {
                    eq("comment_id", comment.id)
                    eq("user_id", me)
                }
            }
        } else {
            client.from("comment_likes").insert(NewCommentLike(comment.id))
        }
        updatePost(comment.postId) { post ->
            post.copy(
                comments = post.comments.map {
                    if (it.id != comment.id) it
                    else it.copy(heartedByMe = !comment.heartedByMe, hearts = (it.hearts + if (comment.heartedByMe) -1 else 1).coerceAtLeast(0))
                },
            )
        }
    }

    suspend fun deleteComment(comment: Comment) = call {
        client.from("post_comments").delete { filter { eq("id", comment.id) } }
        if (comment.mine) comment.photoPath?.let { runCatching { client.storage.from(POST_PHOTOS).delete(it) } }
        // Its replies go with it (on delete cascade).
        updatePost(comment.postId) { post -> post.copy(comments = post.comments.filterNot { it.id == comment.id || it.parentId == comment.id }) }
    }

    // ---- Messages (Chats) ----

    @OptIn(ExperimentalTime::class)
    suspend fun refreshMessages() = call {
        val me = myId()
        val rows = client.from("messages").select {
            order("created_at", Order.DESCENDING)
            limit(MESSAGES_SIZE.toLong())
        }.decodeList<MessageRow>()
        val people = profiles(rows.flatMap { listOf(it.sender, it.recipient) })
        val urls = signedUrls(POST_PHOTOS, rows.mapNotNull { it.photoPath })
        _messages.value = rows.mapNotNull { row ->
            ChatMessage(
                id = row.id,
                from = people[row.sender] ?: return@mapNotNull null,
                to = people[row.recipient] ?: return@mapNotNull null,
                body = row.body,
                createdAt = millis(row.createdAt),
                mine = row.sender == me,
                photoPath = row.photoPath,
                photoUrl = row.photoPath?.let { urls[it] },
            )
        }
    }

    // ---- Notifications ----

    suspend fun refreshNotifications() = call {
        val rows = client.from("notifications").select {
            order("created_at", Order.DESCENDING)
            limit(NOTIFICATIONS_SIZE.toLong())
        }.decodeList<NotificationRow>()
        val people = profiles(rows.map { it.actor })
        _notifications.value = rows.mapNotNull { r ->
            AppNotification(
                id = r.id,
                kind = r.kind,
                actor = people[r.actor] ?: return@mapNotNull null,
                postId = r.postId,
                commentId = r.commentId,
                createdAt = millis(r.createdAt),
                read = r.readAt != null,
            )
        }
    }

    /** Marks every notification as read (the list stays, without the dots). */
    @OptIn(ExperimentalTime::class)
    suspend fun markNotificationsRead() = call {
        if (_notifications.value.none { !it.read }) return@call
        client.from("notifications").update({ set("read_at", kotlin.time.Clock.System.now().toString()) }) {
            filter { exact("read_at", null) }
        }
        _notifications.value = _notifications.value.map { it.copy(read = true) }
    }

    /** You opened the chat with [person]: their message notifications count as read. */
    @OptIn(ExperimentalTime::class)
    suspend fun markChatNotificationsRead(person: String) = call {
        fun AppNotification.fromChat() = !read && actor.id == person && kind in CHAT_KINDS
        if (_notifications.value.none { it.fromChat() }) return@call
        client.from("notifications").update({ set("read_at", kotlin.time.Clock.System.now().toString()) }) {
            filter {
                exact("read_at", null)
                eq("actor", person)
                isIn("kind", CHAT_KINDS)
            }
        }
        _notifications.value = _notifications.value.map { if (it.fromChat()) it.copy(read = true) else it }
    }

    suspend fun clearNotifications() = call {
        client.from("notifications").delete { filter { neq("id", "00000000-0000-0000-0000-000000000000") } }
        _notifications.value = emptyList()
    }

    suspend fun sendMessage(to: Profile, body: String) = call {
        val text = body.trim().take(2000)
        if (text.isEmpty()) return@call
        client.from("messages").insert(NewMessage(to.id, text))
        refreshMessages()
    }

    /** Sends a photo ([jpeg], already made small) with optional [text] to a friend. */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun sendPhotoMessage(to: Profile, jpeg: ByteArray, text: String) = call {
        val me = myId()
        val path = "$me/${Uuid.random()}.jpg"
        client.storage.from(POST_PHOTOS).upload(path, jpeg) { upsert = false }
        val body = text.trim().take(2000).ifEmpty { ChatMessage.PHOTO_ONLY }
        try {
            client.from("messages").insert(NewPhotoMessage(to.id, body, path))
        } catch (e: Exception) {
            runCatching { client.storage.from(POST_PHOTOS).delete(path) }
            throw e
        }
        refreshMessages()
    }

    suspend fun deleteMessage(message: ChatMessage) = call {
        client.from("messages").delete { filter { eq("id", message.id) } }
        if (message.mine) message.photoPath?.let { runCatching { client.storage.from(POST_PHOTOS).delete(it) } }
        _messages.value = _messages.value?.filterNot { it.id == message.id }
    }

    // ---- "Friends can see my recipes" ----

    /** Turns sharing your cookbook on or off. Off removes your uploaded copy right away. */
    suspend fun setShareRecipes(on: Boolean) = call {
        val current = (account.value as? Account.SignedIn)?.profile ?: throw SocialException(SocialProblem.FAILED)
        client.from("profiles").update({ set("share_recipes", on) }) { filter { eq("id", current.id) } }
        _account.value = Account.SignedIn(current.copy(shareRecipes = on))
        if (!on) removeSharedRecipes()
    }

    private suspend fun removeSharedRecipes() {
        val me = myId()
        val rows = client.from("shared_recipes").select { filter { eq("owner", me) } }.decodeList<SharedRecipeRow>()
        client.from("shared_recipes").delete { filter { eq("owner", me) } }
        val photos = rows.mapNotNull { it.photoPath }
        if (photos.isNotEmpty()) runCatching { client.storage.from(RECIPE_PHOTOS).delete(photos) }
    }

    /**
     * Brings your shared copy up to date with [recipes]: uploads new and changed ones (by
     * updatedAt), removes deleted ones. Does nothing unless sharing is on.
     *
     * Every device numbers its recipes from 1, so the server number also holds the [device]
     * (see [SharedIds]): a device only changes its own copies, never those of your other devices.
     */
    suspend fun syncMyRecipes(device: Long, recipes: List<RecipeUpload>) = call {
        val profile = (account.value as? Account.SignedIn)?.profile ?: return@call
        if (!profile.shareRecipes) return@call
        val me = profile.id
        val server = client.from("shared_recipes").select { filter { eq("owner", me) } }
            .decodeList<SharedRecipeRow>().associateBy { it.localId }
        val plan = SharedIds.plan(device, recipes, server.values.map { SharedIds.Copy(it.localId, it.updatedAt, it.title) })
        for (recipe in recipes) {
            val id = SharedIds.serverId(device, recipe.localId)
            val old = server[id]
            if (old != null && old.updatedAt == recipe.updatedAt) continue
            val photoPath = recipe.photo()?.let { jpeg ->
                "$me/$id-${recipe.updatedAt}.jpg".also {
                    client.storage.from(RECIPE_PHOTOS).upload(it, jpeg) { upsert = true }
                }
            }
            client.from("shared_recipes").upsert(
                SharedRecipeRow(me, id, SharedIds.title(recipe.title), recipe.recipe, photoPath, recipe.updatedAt),
            )
            old?.photoPath?.takeIf { it != photoPath }?.let { runCatching { client.storage.from(RECIPE_PHOTOS).delete(it) } }
        }
        val gone = server.values.filter { it.localId in plan }
        if (gone.isNotEmpty()) {
            client.from("shared_recipes").delete {
                filter {
                    eq("owner", me)
                    isIn("local_id", gone.map { it.localId })
                }
            }
            val photos = gone.mapNotNull { it.photoPath }
            if (photos.isNotEmpty()) runCatching { client.storage.from(RECIPE_PHOTOS).delete(photos) }
        }
    }

    /** A friend's shared recipes (empty when they don't share), A to Z. */
    suspend fun friendRecipes(friend: Profile): List<FriendRecipe> = call {
        val rows = client.from("shared_recipes").select { filter { eq("owner", friend.id) } }.decodeList<SharedRecipeRow>()
        val urls = signedUrls(RECIPE_PHOTOS, rows.mapNotNull { it.photoPath })
        SharedIds.withoutDoubles(rows, { it.localId }, { it.title }, { it.updatedAt })
            .map { FriendRecipe(friend, it.localId, it.title, it.recipe, it.photoPath?.let { p -> urls[p] }) }
            .sortedBy { it.title.lowercase() }
    }

    /** Removes a post (yours, or one sent to you). Your photo goes when no post of yours uses it. */
    suspend fun deletePost(post: FeedPost) = call {
        val me = myId()
        client.from("posts").delete { filter { eq("id", post.id) } }
        val path = post.photoPath
        if (post.mine && path != null) {
            val stillUsed = client.from("posts").select {
                filter {
                    eq("author", me)
                    eq("photo_path", path)
                }
            }.decodeList<PostRow>().isNotEmpty()
            if (!stillUsed) runCatching { client.storage.from(POST_PHOTOS).delete(path) }
        }
        _feed.value = _feed.value?.filterNot { it.id == post.id }
    }

    /** Runs a server call and turns its errors into [SocialException]s. */
    // ---- Report a problem ----

    private val _isAdmin = MutableStateFlow(false)

    /** True for the app's admins (Seppe): they see the Reports list. */
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    suspend fun refreshAdmin() {
        _isAdmin.value = client.auth.currentUserOrNull() != null && runCatching {
            client.postgrest.rpc("is_admin").decodeAs<Boolean>()
        }.onFailure { log(it) }.getOrDefault(false)
    }

    /** Sends a report, with or without an account. The screenshot goes first, in a private folder. */
    @OptIn(ExperimentalUuidApi::class)
    suspend fun sendProblemReport(
        message: String,
        details: String?,
        screenshotJpeg: ByteArray?,
        appVersion: String,
        platform: String,
    ) = call {
        val path = screenshotJpeg?.let { jpeg ->
            try {
                "${Uuid.random()}.jpg".also { client.storage.from(REPORTS).upload(it, jpeg) { upsert = false } }
            } catch (e: RestException) {
                log(e)
                null // refused (too many in a short time): the words matter most
            }
        }
        client.from("problem_reports").insert(
            NewProblemReport(message.trim().take(4000), details?.take(20000), path, appVersion.take(40), platform.take(200)),
        )
    }

    /** Newest first (admins only). */
    suspend fun problemReports(): List<ProblemReport> = call {
        val rows = client.from("problem_reports").select {
            order("created_at", Order.DESCENDING)
            limit(100)
        }.decodeList<ProblemReportRow>()
        val people = runCatching { profiles(rows.mapNotNull { it.reporter }) }.getOrDefault(emptyMap())
        val urls = signedUrls(REPORTS, rows.mapNotNull { it.screenshotPath })
        rows.map { r ->
            ProblemReport(
                id = r.id, message = r.message, details = r.details, appVersion = r.appVersion, platform = r.platform,
                createdAt = r.createdAt, done = r.doneAt != null, reporter = r.reporter?.let { people[it] },
                screenshotUrl = r.screenshotPath?.let { urls[it] }, screenshotPath = r.screenshotPath,
            )
        }
    }

    suspend fun setProblemReportDone(id: String, done: Boolean) = call {
        client.from("problem_reports").update({
            set<String?>("done_at", if (done) kotlin.time.Clock.System.now().toString() else null)
        }) { filter { eq("id", id) } }
    }

    suspend fun deleteProblemReport(report: ProblemReport) = call {
        report.screenshotPath?.let { runCatching { client.storage.from(REPORTS).delete(it) } }
        client.from("problem_reports").delete { filter { eq("id", report.id) } }
    }

    private suspend fun <T> call(block: suspend () -> T): T = try {
        block()
    } catch (e: SocialException) {
        log(e)
        throw e
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: HttpRequestException) {
        log(e)
        throw SocialException(SocialProblem.NO_CONNECTION, e)
    } catch (e: RestException) {
        log(e)
        val text = "${e.error} ${e.message}".lowercase()
        throw SocialException(
            when {
                "invalid_credentials" in text || "invalid login" in text -> SocialProblem.WRONG_LOGIN
                "user_already_exists" in text || "already registered" in text || "email_exists" in text -> SocialProblem.EMAIL_TAKEN
                "weak_password" in text || "password should" in text -> SocialProblem.WEAK_PASSWORD
                "email_address_invalid" in text || "validation_failed" in text -> SocialProblem.EMAIL_INVALID
                "23505" in text || "duplicate key" in text -> SocialProblem.USERNAME_TAKEN
                "username_format" in text -> SocialProblem.USERNAME_INVALID
                "email_not_confirmed" in text -> SocialProblem.EMAIL_NOT_CONFIRMED
                "otp_expired" in text || "token has expired" in text || "otp" in text && "invalid" in text -> SocialProblem.CODE_INVALID
                "rate_limit" in text || "rate limit" in text || e.statusCode == 429 -> SocialProblem.TOO_MANY_TRIES
                "jwt" in text || "session_not_found" in text || "refresh_token" in text || e.statusCode == 401 ->
                    SocialProblem.SIGNED_OUT
                "42501" in text || "row-level security" in text || "permission denied" in text || e.statusCode == 403 ->
                    SocialProblem.NOT_ALLOWED
                e.statusCode >= 500 -> SocialProblem.SERVER_TROUBLE
                else -> SocialProblem.FAILED
            },
            e,
        )
    } catch (e: Exception) {
        log(e)
        throw SocialException(if (isNetworkError(e)) SocialProblem.NO_CONNECTION else SocialProblem.FAILED, e)
    }

    /** Shows up in the phone's log (logcat, tag System.out) and in problem reports; never includes passwords. */
    private fun log(e: Throwable) {
        AppLog.add("social: ${(e as? SocialException)?.problem ?: ""} ${e::class.simpleName}: ${e.message?.lineSequence()?.firstOrNull()?.take(200)}")
        println("CookbookSocial: ${(e as? SocialException)?.let { "${it.problem} ${it.detail} / " }.orEmpty()}${e::class.simpleName}: ${e.message?.take(500)} / cause: ${e.cause?.let { "${it::class.simpleName}: ${it.message?.take(300)}" }}")
    }

    private fun isNetworkError(e: Throwable): Boolean {
        var t: Throwable? = e
        while (t != null) {
            val name = t::class.simpleName.orEmpty()
            if ("IOException" in name || "UnknownHost" in name || "Timeout" in name || "Connect" in name) return true
            t = t.cause
        }
        return false
    }

    companion object {
        const val MAX_BIO = 160
        private const val AVATARS = "avatars"
        private const val POST_PHOTOS = "post-photos"
        private const val RECIPE_PHOTOS = "recipe-photos"
        private const val REPORTS = "problem-reports"
        /** Notifications that are about a chat: messages, and recipes sent there. */
        private val CHAT_KINDS = listOf("message", "share")
        private const val MAX_FOLDER_PAGES = 100
        private const val FEED_SIZE = 60
        private const val MESSAGES_SIZE = 300
        private const val NOTIFICATIONS_SIZE = 60
        private const val MIN_PASSWORD = 8

        /** 3 to 20 characters: lowercase letters, digits, dot and underscore. */
        fun cleanUsername(input: String): String? =
            input.trim().removePrefix("@").lowercase().takeIf { Regex("^[a-z0-9._]{3,20}$").matches(it) }
    }
}

/** The app's own link address for sign-in mails (the Android manifest lists the same). */
internal val AUTH_SCHEME = if (BuildChannel.BETA) "yummibeta" else "yummi"
internal const val AUTH_HOST = "login"
private const val META_USERNAME = "username"
private const val META_NAME = "display_name"
