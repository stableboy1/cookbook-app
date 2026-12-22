package io.github.stableboy1.cookbook.platform

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.os.Build
import android.os.ParcelFileDescriptor
import io.github.stableboy1.cookbook.data.DATABASE_NAME
import java.io.File

/**
 * What Android's own backup (Google account) and copying to a new phone take along. Google gives an
 * app 25 MB and keeps nothing at all of an app that goes over it, so the recipes go first and then as
 * many photos as fit, newest first. Phone to phone has no such limit: everything goes.
 * Not included: the sign-in (you sign in again on a new phone) and caches.
 */
class CookbookBackupAgent : BackupAgent() {

    override fun onFullBackup(data: FullBackupDataOutput) {
        val database = getDatabasePath(DATABASE_NAME)
        // Recent changes can still be in the "-wal" file next to the database.
        val recipes = listOf(database, File(database.path + "-wal")).filter { it.isFile }
        val photos = File(filesDir, "photos").listFiles().orEmpty().filter { it.isFile }.sortedByDescending { it.lastModified() }
        val toPhone = Build.VERSION.SDK_INT >= 28 && data.transportFlags and FLAG_DEVICE_TO_DEVICE_TRANSFER != 0
        val limit = if (toPhone || data.quota <= 0) Long.MAX_VALUE else data.quota / 10 * 9
        for (file in recipes + fitting(photos, limit - recipes.sumOf { sizeInBackup(it.length()) }) { it.length() }) {
            fullBackupFile(file, data)
        }
    }

    // Only for the older key/value backup, which the app doesn't use.
    override fun onBackup(old: ParcelFileDescriptor?, data: BackupDataOutput?, new: ParcelFileDescriptor?) = Unit
    override fun onRestore(data: BackupDataInput?, version: Int, new: ParcelFileDescriptor?) = Unit

    companion object {
        /** A file in the backup: its bytes in blocks of 512, and up to three blocks of headers. */
        fun sizeInBackup(bytes: Long): Long = (bytes + 511) / 512 * 512 + 3 * 512

        /** The first [files] that together stay within [room]. */
        fun <T> fitting(files: List<T>, room: Long, size: (T) -> Long): List<T> {
            var left = room
            return files.takeWhile { file ->
                left -= sizeInBackup(size(file))
                left >= 0
            }
        }
    }
}
