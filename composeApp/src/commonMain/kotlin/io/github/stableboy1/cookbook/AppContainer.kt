package io.github.stableboy1.cookbook

import io.github.stableboy1.cookbook.data.AppDatabase
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.RecipeRepository
import io.github.stableboy1.cookbook.platform.PhotoStorage
import io.github.stableboy1.cookbook.platform.NoPush
import io.github.stableboy1.cookbook.platform.PushMessaging
import io.github.stableboy1.cookbook.platform.TimerAlarm
import io.github.stableboy1.cookbook.social.PushNotifications
import io.github.stableboy1.cookbook.timer.TimerManager
import io.github.stableboy1.cookbook.social.RecipeSharing
import io.github.stableboy1.cookbook.social.SocialService

/** Manual dependency wiring: one database and repository for the whole app. */
class AppContainer(
    database: AppDatabase,
    val photoStorage: PhotoStorage,
    val alarm: TimerAlarm = SilentAlarm,
    val push: PushMessaging = NoPush,
) {
    val repository = RecipeRepository(database.recipeDao(), photoStorage)
    val backup = BackupService(repository)

    /** Accounts and friends (online). Created on first use, so the cookbook never waits for it. */
    val social by lazy { SocialService() }

    /** "Friends can see my recipes": keeps the online copy in step with the cookbook. */
    val recipeSharing by lazy { RecipeSharing(social, repository) }

    /** Push notifications on this device (Settings switch). */
    val pushNotifications by lazy { PushNotifications(push, social, repository) }

    /** Kitchen timers, shared by all screens. */
    val timers = TimerManager(alarm)
}

private object SilentAlarm : TimerAlarm {
    override fun start(sound: Boolean, vibrate: Boolean) = Unit
    override fun stop() = Unit
}
