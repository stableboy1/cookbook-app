package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable
import io.github.stableboy1.cookbook.data.BackupService

sealed interface BackupResult {
    data class Exported(val count: Int) : BackupResult
    data class Imported(val imported: Int, val skipped: Int) : BackupResult
    data object ExportFailed : BackupResult
    data object ImportFailed : BackupResult
}

interface BackupLauncher {
    /** Lets the user pick where to save a backup file. */
    fun exportRecipes()

    /**
     * Makes a backup file and opens the share sheet with it (mail, Drive, ...).
     * Reports only failures: the share sheet itself is the success.
     */
    fun shareBackup(subject: String, body: suspend (recipeCount: Int) -> String, chooserTitle: String)

    /** Imports a file opened from another app (e.g. a recipe file tapped in WhatsApp or mail). */
    fun importFrom(fileRef: String)

    /** Lets the user pick a backup (.zip) or recipes (.json) file to import. */
    fun importRecipes()
}

@Composable
expect fun rememberBackupLauncher(service: BackupService, onResult: (BackupResult) -> Unit): BackupLauncher
