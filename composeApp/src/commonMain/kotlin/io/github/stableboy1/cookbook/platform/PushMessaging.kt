package io.github.stableboy1.cookbook.platform

import kotlinx.coroutines.flow.MutableStateFlow

/** How the server reaches this device: a Firebase token, or a Web Push subscription. */
data class PushDevice(val token: String, val platform: String, val subscriptionJson: String? = null)

/** Why push notifications can't be turned on here. */
enum class PushProblem { NOT_SUPPORTED, ADD_TO_HOME_SCREEN, BLOCKED, FAILED }

class PushException(val problem: PushProblem) : Exception(problem.name)

/** Push notifications on this device: Firebase on Android, Web Push in the web app. */
interface PushMessaging {
    /** Null when push works here, else why not (shown in Settings). */
    val problem: PushProblem?

    /**
     * Call directly inside the tap, before anything waits: browsers only show the
     * permission question when it starts from a tap.
     */
    fun startPermissionRequest() = Unit

    /**
     * This device's registration. [ask]: may show the permission question.
     * [serverKey] gives the server's public Web Push key (web only).
     * Throws [PushException] when it can't.
     */
    suspend fun register(ask: Boolean, serverKey: suspend () -> String?): PushDevice

    /** The screen a tapped notification asked for ("chats", "friends", "notifications"), until handled. */
    val opened: MutableStateFlow<String?>
}

object NoPush : PushMessaging {
    override val problem = PushProblem.NOT_SUPPORTED
    override suspend fun register(ask: Boolean, serverKey: suspend () -> String?): PushDevice =
        throw PushException(PushProblem.NOT_SUPPORTED)
    override val opened = MutableStateFlow<String?>(null)
}
