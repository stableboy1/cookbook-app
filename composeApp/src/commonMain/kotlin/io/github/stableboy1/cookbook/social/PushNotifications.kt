package io.github.stableboy1.cookbook.social

import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.platform.PushException
import io.github.stableboy1.cookbook.platform.PushMessaging
import io.github.stableboy1.cookbook.platform.PushProblem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * The Settings switch "Notifications on this phone": registers this device with the server,
 * so likes, comments, friend requests and messages arrive while the app is closed.
 */
class PushNotifications(
    private val push: PushMessaging,
    private val social: SocialService,
    private val repository: RecipeRepository,
) {
    val enabled: Flow<Boolean> = repository.observePushEnabled()
    val problem: PushProblem? get() = push.problem

    /** Start this inside the tap (see [PushMessaging.startPermissionRequest]). */
    fun startPermissionRequest() = push.startPermissionRequest()

    /** Turns push on for this device. Throws [PushException] or [SocialException]. */
    suspend fun turnOn() {
        if (!social.isSignedIn) throw SocialException(SocialProblem.SIGNED_OUT)
        val device = push.register(ask = true, serverKey = social::webPushKey)
        social.registerPushDevice(device, language())
        repository.setPushEnabled(true)
    }

    suspend fun turnOff() {
        repository.setPushEnabled(false)
        social.pushToken?.let { runCatching { social.unregisterPushDevice(it) } }
    }

    /**
     * Keeps the server's copy current (new token, other account, other language).
     * Called at start, after signing in and when the language changes. Never asks anything.
     */
    suspend fun refresh() {
        if (!repository.observePushEnabled().first() || !social.isSignedIn || push.problem != null) return
        try {
            val device = push.register(ask = false, serverKey = social::webPushKey)
            social.registerPushDevice(device, language())
        } catch (e: PushException) {
            // Permission taken away in the phone's settings: show the switch as off.
            if (e.problem == PushProblem.BLOCKED) repository.setPushEnabled(false)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            println("CookbookSocial: push refresh failed: ${e.message}")
        }
    }

    private suspend fun language(): String = repository.observeLanguage().first().code
}
