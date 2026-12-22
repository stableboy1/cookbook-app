package io.github.stableboy1.cookbook.ui.social

import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Job
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.Ingredient
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.platform.downloadPhoto
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.photo_error
import io.github.stableboy1.cookbook.resources.feed_already_have
import io.github.stableboy1.cookbook.social.ChatMessage
import io.github.stableboy1.cookbook.social.Comment
import io.github.stableboy1.cookbook.social.FeedPost
import io.github.stableboy1.cookbook.social.FriendRecipe
import io.github.stableboy1.cookbook.social.PostRecipe
import io.github.stableboy1.cookbook.social.Profile
import io.github.stableboy1.cookbook.platform.shareJpeg
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.social.SocialProblem
import io.github.stableboy1.cookbook.social.SocialService
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import io.github.stableboy1.cookbook.platform.avatarJpeg
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class FeedViewModel(
    val social: SocialService,
    private val backup: BackupService,
    private val repository: RecipeRepository,
) : ViewModel() {
    val account = social.account

    /** All your own recipes, newest first: to pick one for a new post. */
    val myRecipes: kotlinx.coroutines.flow.Flow<List<io.github.stableboy1.cookbook.data.RecipeSummary>> =
        repository.observeRecipes(io.github.stableboy1.cookbook.data.RecipeFilter(), io.github.stableboy1.cookbook.data.RecipeSort.NEWEST_FIRST)

    suspend fun myRecipe(id: Long) = repository.getRecipe(id)

    /** See [RecipeRepository.observeChatsSeen]. */
    val chatsSeen = repository.observeChatsSeen()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    /** The chat with [person] is open: its notifications are read too. */
    fun markChatNotificationsRead(person: String) {
        viewModelScope.launch { runCatching { social.markChatNotificationsRead(person) } }
    }

    /** [key] is a friend's id, or "*" for the moment counting unread messages started. */
    fun markChatSeen(key: String, time: Long) {
        viewModelScope.launch {
            val seen = repository.observeChatsSeen().first().orEmpty()
            if ((seen[key] ?: -1L) < time) repository.setChatsSeen(seen + (key to time))
        }
    }

    /** Your own recipes that have a photo, newest first: candidates for your profile showcase. */
    val photoRecipes: kotlinx.coroutines.flow.Flow<List<io.github.stableboy1.cookbook.data.RecipeSummary>> =
        myRecipes.map { list -> list.filter { it.photoPath != null } }

    /** Saves the showcase: recipe photos are made square and uploaded. */
    suspend fun saveShowcase(postIds: List<String>, recipes: List<Pair<Long, String>>) {
        val paths = repository.observeRecipes(io.github.stableboy1.cookbook.data.RecipeFilter(), io.github.stableboy1.cookbook.data.RecipeSort.NEWEST_FIRST)
            .first().associate { it.id to it.photoPath }
        social.setShowcase(postIds, recipes) { rid -> paths[rid]?.let { avatarJpeg(it) } }
    }
    val feed = social.feed
    val friends = social.friends
    val notifications = social.notifications

    var refreshing by mutableStateOf(false)
        private set

    /** Posts being saved to the cookbook (shows a spinner on their button). */
    var saving by mutableStateOf(setOf<String>())
        private set

    /** Posts saved (or already in the cookbook) during this visit: their button shows a tick. */
    var savedKeys by mutableStateOf(setOf<String>())
        private set

    private val _messages = Channel<SocialViewModel.Message>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    /** The last refresh failed for lack of internet: the screen shows a calm banner, not an error. */
    var offline by mutableStateOf(false)
        private set

    fun refresh() {
        if (refreshing) return
        viewModelScope.launch {
            refreshing = true
            try {
                social.refreshFeed()
                social.refreshFriends()
                social.refreshMessages()
                runCatching { social.refreshNotifications() }
                offline = false
            } catch (e: SocialException) {
                offline = e.problem == SocialProblem.NO_CONNECTION
                if (!offline) _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            } finally {
                refreshing = false
                markSeen()
            }
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch { runCatching { social.markNotificationsRead() } }
    }

    fun clearNotifications() {
        viewModelScope.launch { runCatching { social.clearNotifications() } }
    }

    /** "Add friend" from someone's name in the comments. */
    fun addFriend(profile: Profile) {
        viewModelScope.launch {
            try {
                social.sendRequest(profile)
            } catch (e: SocialException) {
                _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun markSeen() {
        viewModelScope.launch { repository.setFeedSeen(Clock.System.now().toEpochMilliseconds()) }
    }

    /** Copies a friend's recipe (and photo) into your own cookbook. */
    fun save(post: FeedPost) = save(post.id, post.title, post.recipe, post.photoUrl)

    fun save(recipe: FriendRecipe) = save("${recipe.owner.id}/${recipe.localId}", recipe.title, recipe.recipe, recipe.photoUrl)

    private fun save(key: String, title: String, recipe: PostRecipe, photoUrl: String?) {
        if (key in saving) return
        viewModelScope.launch {
            saving = saving + key
            try {
                val photo = photoUrl?.let { downloadPhoto(it) }
                val saved = backup.importShared(
                    title = title,
                    ingredients = recipe.ingredients.map { Ingredient(it.quantity, it.unit, it.name) },
                    steps = recipe.steps,
                    notes = recipe.notes,
                    tags = recipe.tags,
                    photoPath = photo,
                    servings = recipe.servings,
                    totalMinutes = recipe.minutes,
                    vegetarian = recipe.vegetarian,
                    difficulty = recipe.difficulty,
                )
                savedKeys = savedKeys + key
                if (!saved) _messages.send(SocialViewModel.Message(Res.string.feed_already_have))
            } finally {
                saving = saving - key
            }
        }
    }

    private fun attempt(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: SocialException) {
                _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            }
        }
    }

    fun acceptFriend(person: Profile) = attempt { social.accept(person) }

    fun removeFriend(person: Profile) = attempt { social.remove(person) }

    fun toggleLike(post: FeedPost) = attempt { social.toggleLike(post) }

    /** True while a comment or "I made this" photo is being sent. */
    var sending by mutableStateOf(false)
        private set

    /** A comment; [madeIt] (or a [photoPath], a photo in app storage) makes it an "I made this" reply. */
    fun comment(
        post: FeedPost,
        body: String,
        photoPath: String? = null,
        replyTo: Comment? = null,
        madeIt: Boolean = photoPath != null,
        onDone: () -> Unit = {},
    ) {
        if (sending) return
        viewModelScope.launch {
            sending = true
            try {
                val jpeg = photoPath?.let { shareJpeg(it) }
                social.comment(post, body, jpeg, madeIt = madeIt, replyTo = replyTo)
                onDone()
            } catch (e: SocialException) {
                _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            } finally {
                photoPath?.let { repository.deletePhoto(it) }
                sending = false
            }
        }
    }

    /** Posts a photo (in app storage) with optional [text] straight to your Feed. */
    fun postPhoto(photoPath: String, text: String, onDone: () -> Unit) {
        if (sending) return
        viewModelScope.launch {
            sending = true
            try {
                val jpeg = shareJpeg(photoPath)
                val title = text.trim().lineSequence().firstOrNull()?.take(80)?.ifBlank { null } ?: "\uD83D\uDCF7"
                social.share(title, PostRecipe(photoOnly = true), jpeg, text, toFeed = true, to = emptyList())
                repository.deletePhoto(photoPath)
                onDone()
            } catch (e: SocialException) {
                _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            } finally {
                sending = false
            }
        }
    }

    /** Sends a photo (in app storage) in a chat; the local copy is removed afterwards. */
    fun sendPhotoMessage(to: Profile, photoPath: String, text: String, onSent: () -> Unit = {}) {
        if (sending) return
        viewModelScope.launch {
            sending = true
            try {
                val jpeg = shareJpeg(photoPath)
                if (jpeg == null) {
                    _messages.send(SocialViewModel.Message(Res.string.photo_error))
                } else {
                    social.sendPhotoMessage(to, jpeg, text)
                    onSent()
                }
                repository.deletePhoto(photoPath)
            } catch (e: SocialException) {
                _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            } finally {
                sending = false
            }
        }
    }

    /** The photo for a new post was dropped. */
    fun discardPhoto(photoPath: String) {
        viewModelScope.launch { repository.deletePhoto(photoPath) }
    }

    /** Comments being deleted: hidden at once, really gone a few seconds later (so Undo can bring them back). */
    var hiddenComments by mutableStateOf(setOf<String>())
        private set

    /** The comment that was just deleted, while Undo is offered. */
    var undoComment by mutableStateOf<Comment?>(null)
        private set
    private var deleteJob: Job? = null

    fun deleteComment(comment: Comment) {
        deleteJob?.cancel() // An earlier one goes through now.
        hiddenComments += comment.id
        undoComment = comment
        deleteJob = viewModelScope.launch {
            try {
                delay(UNDO_MILLIS)
            } finally {
                // Also when the screen closes before the time is up.
                if (comment.id in hiddenComments) withContext(NonCancellable) {
                    if (undoComment == comment) undoComment = null
                    try {
                        social.deleteComment(comment)
                    } catch (e: SocialException) {
                        _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
                    }
                    hiddenComments -= comment.id
                }
            }
        }
    }

    fun undoDeleteComment() {
        val comment = undoComment ?: return
        undoComment = null
        hiddenComments -= comment.id
        deleteJob?.cancel()
    }

    fun toggleCommentHeart(comment: Comment) = attempt { social.toggleCommentHeart(comment) }

    val chatMessages = social.messages

    /** True while a text message is on its way. */
    var sendingText by mutableStateOf(false)
        private set

    /** [onSent] only runs when it really went out, so a failed message stays in the text field. */
    fun sendMessage(to: Profile, body: String, onSent: () -> Unit) {
        if (sendingText) return
        sendingText = true
        attempt {
            try {
                social.sendMessage(to, body)
                onSent()
            } finally {
                sendingText = false
            }
        }
    }

    fun deleteMessage(message: ChatMessage) = attempt { social.deleteMessage(message) }

    fun delete(post: FeedPost) {
        viewModelScope.launch {
            try {
                social.deletePost(post)
            } catch (e: SocialException) {
                _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            }
        }
    }

    private companion object {
        const val UNDO_MILLIS = 5_000L
    }
}
