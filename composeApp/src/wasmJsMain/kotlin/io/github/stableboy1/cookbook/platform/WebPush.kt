package io.github.stableboy1.cookbook.platform

import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.js.Promise

private fun pushProblemJs(): String = js("globalThis.cookbookWeb.pushProblem()")
private fun pushStartPermissionJs(): Unit = js("globalThis.cookbookWeb.pushStartPermission()")
private fun pushRegisterJs(ask: Boolean, key: String?): Promise<JsString?> = js("globalThis.cookbookWeb.pushRegister(ask, key)")
private fun pushTakeOpenedJs(): String = js("globalThis.cookbookWeb.pushTakeOpened()")

/** Web Push (iPhone/iPad from iOS 16.4, once the app is on the Home Screen). */
object WebPush : PushMessaging {
    override val problem: PushProblem?
        get() = when (runCatching { pushProblemJs() }.getOrDefault("NOT_SUPPORTED")) {
            "" -> null
            "ADD_TO_HOME_SCREEN" -> PushProblem.ADD_TO_HOME_SCREEN
            else -> PushProblem.NOT_SUPPORTED
        }

    override val opened = MutableStateFlow<String?>(null)

    init {
        // A tapped notification: the address (new window) or a note from the service worker.
        MainScope().launch {
            while (true) {
                runCatching { pushTakeOpenedJs() }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { opened.value = it }
                delay(1_000)
            }
        }
    }

    override fun startPermissionRequest() {
        runCatching { pushStartPermissionJs() }
    }

    override suspend fun register(ask: Boolean, serverKey: suspend () -> String?): PushDevice {
        problem?.let { throw PushException(it) }
        val key = serverKey()
        val result = pushRegisterJs(ask, key).text() ?: "ERR:FAILED"
        when (result) {
            "ERR:BLOCKED" -> throw PushException(PushProblem.BLOCKED)
            "ERR:FAILED" -> throw PushException(PushProblem.FAILED)
        }
        val endpoint = Regex(""""endpoint"\s*:\s*"([^"]+)"""").find(result)?.groupValues?.get(1)
            ?: throw PushException(PushProblem.FAILED)
        return PushDevice(token = endpoint, platform = "web", subscriptionJson = result)
    }
}
