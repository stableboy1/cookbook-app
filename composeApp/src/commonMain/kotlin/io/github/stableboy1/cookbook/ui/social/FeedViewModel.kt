package io.github.stableboy1.cookbook.ui.social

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
import io.github.stableboy1.cookbook.resources.feed_already_have
import io.github.stableboy1.cookbook.resources.feed_saved
import io.github.stableboy1.cookbook.social.FeedPost
import io.github.stableboy1.cookbook.social.SocialException
import io.github.stableboy1.cookbook.social.SocialProblem
import io.github.stableboy1.cookbook.social.SocialService
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class FeedViewModel(
    val social: SocialService,
    private val backup: BackupService,
    private val repository: RecipeRepository,
) : ViewModel() {
    val account = social.account
    val feed = social.feed
    val friends = social.friends

    var refreshing by mutableStateOf(false)
        private set

    /** Posts being saved to the cookbook (shows a spinner on their button). */
    var saving by mutableStateOf(setOf<String>())
        private set

    private val _messages = Channel<SocialViewModel.Message>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    fun refresh() {
        if (refreshing) return
        viewModelScope.launch {
            refreshing = true
            try {
                social.refreshFeed()
                social.refreshFriends()
            } catch (e: SocialException) {
                _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            } finally {
                refreshing = false
                markSeen()
            }
        }
    }

    @OptIn(ExperimentalTime::class)
    fun markSeen() {
        viewModelScope.launch { repository.setFeedSeen(Clock.System.now().toEpochMilliseconds()) }
    }

    /** Copies a friend's recipe (and photo) into your own cookbook. */
    fun save(post: FeedPost) {
        if (post.id in saving) return
        viewModelScope.launch {
            saving = saving + post.id
            try {
                val photo = post.photoUrl?.let { downloadPhoto(it) }
                val saved = backup.importShared(
                    title = post.title,
                    ingredients = post.recipe.ingredients.map { Ingredient(it.quantity, it.unit, it.name) },
                    steps = post.recipe.steps,
                    notes = post.recipe.notes,
                    tags = post.recipe.tags,
                    photoPath = photo,
                )
                _messages.send(SocialViewModel.Message(if (saved) Res.string.feed_saved else Res.string.feed_already_have))
            } finally {
                saving = saving - post.id
            }
        }
    }

    fun delete(post: FeedPost) {
        viewModelScope.launch {
            try {
                social.deletePost(post)
            } catch (e: SocialException) {
                _messages.send(SocialViewModel.Message(e.problem.message(), e.detail.takeIf { e.problem == SocialProblem.FAILED }))
            }
        }
    }
}
