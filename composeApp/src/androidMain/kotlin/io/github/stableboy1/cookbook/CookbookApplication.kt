package io.github.stableboy1.cookbook

import android.app.Application
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import io.github.stableboy1.cookbook.data.AppDatabase
import io.github.stableboy1.cookbook.data.DATABASE_NAME
import io.github.stableboy1.cookbook.data.buildDatabase
import io.github.stableboy1.cookbook.platform.AndroidPhotoStorage
import io.github.stableboy1.cookbook.platform.AndroidTimerAlarm
import io.github.stableboy1.cookbook.platform.AppContext
import io.github.stableboy1.cookbook.push.AndroidPush

class CookbookApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        AppContext.set(applicationContext)
        val dbFile = getDatabasePath(DATABASE_NAME)
        val database = buildDatabase(
            Room.databaseBuilder<AppDatabase>(context = applicationContext, name = dbFile.absolutePath)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO),
        )
        container = AppContainer(
            database,
            AndroidPhotoStorage(applicationContext),
            AndroidTimerAlarm(applicationContext),
            AndroidPush(applicationContext),
        )
    }
}
