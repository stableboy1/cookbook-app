package io.github.stableboy1.cookbook.social

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.compose.auth.ComposeAuth
import io.github.jan.supabase.compose.auth.composeAuth
import io.github.jan.supabase.compose.auth.googleNativeLogin
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.Storage
import io.github.jan.supabase.storage.storage
import kotlinx.coroutines.CoroutineScope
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
) {
    /** The display name, or the username when there is none. */
    val name: String get() = displayName.ifBlank { username }
}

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
)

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
    NO_CONNECTION, WRONG_LOGIN, EMAIL_TAKEN, USERNAME_TAKEN, USERNAME_INVALID, WEAK_PASSWORD, EMAIL_INVALID, FAILED,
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
        install(Auth)
        install(Postgrest)
        install(Storage)
        install(ComposeAuth) {
            if (GOOGLE_WEB_CLIENT_ID.isNotEmpty()) googleNativeLogin(serverClientId = GOOGLE_WEB_CLIENT_ID)
        }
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
                        }
                        else -> {
                            loadAccount(userId)
                            runCatching { refreshFriends() }
                            runCatching { refreshFeed() }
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

    suspend fun signUp(email: String, password: String, username: String, displayName: String) = call {
        val clean = cleanUsername(username) ?: throw SocialException(SocialProblem.USERNAME_INVALID)
        if (password.length < MIN_PASSWORD) throw SocialException(SocialProblem.WEAK_PASSWORD)
        if (isUsernameTaken(clean)) throw SocialException(SocialProblem.USERNAME_TAKEN)
        client.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        // With "Confirm email" off, sign-up signs you in right away.
        if (client.auth.currentUserOrNull() == null) {
            client.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
        }
        awaitMyId()
        createProfile(clean, displayName)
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

    suspend fun updateProfile(username: String, displayName: String) = call {
        val clean = cleanUsername(username) ?: throw SocialException(SocialProblem.USERNAME_INVALID)
        val current = (account.value as? Account.SignedIn)?.profile ?: throw SocialException(SocialProblem.FAILED)
        if (clean != current.username && isUsernameTaken(clean)) throw SocialException(SocialProblem.USERNAME_TAKEN)
        val updated = current.copy(username = clean, displayName = displayName.trim().take(40))
        client.from("profiles").update({
            set("username", updated.username)
            set("display_name", updated.displayName)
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

    suspend fun signOut() = call { client.auth.signOut() }

    /** Removes your photos, then your account (and with it your profile and friendships). */
    suspend fun deleteAccount() = call {
        val id = myId()
        runCatching {
            val posts = client.storage.from(POST_PHOTOS)
            val mine = posts.list(id).map { "$id/${it.name}" }
            if (mine.isNotEmpty()) posts.delete(mine)
        }
        val bucket = client.storage.from(AVATARS)
        val files = bucket.list(id).map { "$id/${it.name}" }
        if (files.isNotEmpty()) bucket.delete(files)
        client.postgrest.rpc("delete_my_account")
        runCatching { client.auth.signOut() }
        _account.value = Account.SignedOut
    }

    private suspend fun isUsernameTaken(username: String): Boolean =
        !client.postgrest.rpc("username_available", buildJsonObject { put("name", username) }).decodeAs<Boolean>()

    // ---- Friends ----

    suspend fun refreshFriends() = call {
        val me = myId()
        val rows = client.from("friendships").select().decodeList<Friendship>()
        val otherIds = rows.map { if (it.requester == me) it.addressee else it.requester }.distinct()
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
        )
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
        val ids = rows.flatMap { listOfNotNull(it.author, it.recipient) }.distinct()
        val people = if (ids.isEmpty()) {
            emptyMap()
        } else {
            client.from("profiles").select { filter { isIn("id", ids) } }.decodeList<Profile>().associateBy { it.id }
        }
        val paths = rows.mapNotNull { it.photoPath }.distinct()
        val urls = if (paths.isEmpty()) {
            emptyMap()
        } else {
            runCatching {
                client.storage.from(POST_PHOTOS).createSignedUrls(1.hours, paths)
                    .filter { it.error == null }
                    .associate { it.path to it.signedURL }
            }.getOrDefault(emptyMap())
        }
        _feed.value = rows.mapNotNull { row ->
            val author = people[row.author] ?: return@mapNotNull null
            FeedPost(
                id = row.id,
                author = author,
                sentTo = row.recipient?.let { people[it] },
                title = row.title,
                recipe = row.recipe,
                photoPath = row.photoPath,
                photoUrl = row.photoPath?.let { urls[it] },
                caption = row.caption,
                createdAt = runCatching { Instant.parse(row.createdAt).toEpochMilliseconds() }.getOrDefault(0L),
                mine = row.author == me,
            )
        }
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
                else -> SocialProblem.FAILED
            },
            e,
        )
    } catch (e: Exception) {
        log(e)
        throw SocialException(if (isNetworkError(e)) SocialProblem.NO_CONNECTION else SocialProblem.FAILED, e)
    }

    /** Shows up in the phone's log (logcat, tag System.out); never includes passwords. */
    private fun log(e: Throwable) {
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
        private const val AVATARS = "avatars"
        private const val POST_PHOTOS = "post-photos"
        private const val FEED_SIZE = 60
        private const val MIN_PASSWORD = 8

        /** 3 to 20 characters: lowercase letters, digits, dot and underscore. */
        fun cleanUsername(input: String): String? =
            input.trim().removePrefix("@").lowercase().takeIf { Regex("^[a-z0-9._]{3,20}$").matches(it) }
    }
}
