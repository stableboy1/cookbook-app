package io.github.stableboy1.cookbook.push

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import io.github.stableboy1.cookbook.platform.PushDevice
import io.github.stableboy1.cookbook.platform.PushException
import io.github.stableboy1.cookbook.platform.PushMessaging
import io.github.stableboy1.cookbook.platform.PushProblem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Push notifications through Firebase Cloud Messaging. */
class AndroidPush(private val context: Context) : PushMessaging {
    private val ready: Boolean = setUpFirebase(context)

    override val problem: PushProblem? get() = if (ready) null else PushProblem.NOT_SUPPORTED
    override val opened = MutableStateFlow<String?>(null)

    /** Shows Android's "Allow notifications?" (13+); set by the open screen. */
    var askPermission: (suspend () -> Boolean)? = null

    override suspend fun register(ask: Boolean, serverKey: suspend () -> String?): PushDevice {
        if (!ready) throw PushException(PushProblem.NOT_SUPPORTED)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            val granted = if (ask) askPermission?.invoke() ?: false else false
            if (!granted) throw PushException(PushProblem.BLOCKED)
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) throw PushException(PushProblem.BLOCKED)
        val token = try {
            withTimeout(20_000) { firebaseToken() }
        } catch (e: kotlinx.coroutines.CancellationException) {
            if (e is kotlinx.coroutines.TimeoutCancellationException) throw PushException(PushProblem.FAILED)
            throw e
        } catch (e: Exception) {
            println("CookbookSocial: Firebase token failed: ${e.message}")
            throw PushException(PushProblem.FAILED)
        }
        return PushDevice(token, "android")
    }

    private suspend fun firebaseToken(): String = suspendCancellableCoroutine { cont ->
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful && !task.result.isNullOrEmpty()) cont.resume(task.result)
            else cont.resumeWithException(task.exception ?: IllegalStateException("no token"))
        }
    }

    private companion object {
        fun setUpFirebase(context: Context): Boolean {
            if (FirebaseConfig.APP_ID.isEmpty()) return false
            return runCatching {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    FirebaseApp.initializeApp(
                        context,
                        FirebaseOptions.Builder()
                            .setProjectId(FirebaseConfig.PROJECT_ID)
                            .setApplicationId(FirebaseConfig.APP_ID)
                            .setApiKey(FirebaseConfig.API_KEY)
                            .setGcmSenderId(FirebaseConfig.SENDER_ID)
                            .build(),
                    )
                }
                true
            }.getOrElse {
                println("CookbookSocial: Firebase setup failed: ${it.message}")
                false
            }
        }
    }
}
