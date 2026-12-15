package io.github.stableboy1.cookbook.platform

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import io.github.stableboy1.cookbook.data.BackupService
import io.github.stableboy1.cookbook.data.ImportResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Composable
actual fun rememberBackupLauncher(service: BackupService, onResult: (BackupResult) -> Unit): BackupLauncher {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = try {
                BackupResult.Exported(BackupFiles.export(context, uri, service))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                BackupResult.ExportFailed
            }
            currentOnResult(result)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = try {
                val r = BackupFiles.import(context, uri, service)
                BackupResult.Imported(r.imported, r.skipped)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                BackupResult.ImportFailed
            }
            currentOnResult(result)
        }
    }

    return remember(exportLauncher, importLauncher) {
        object : BackupLauncher {
            override fun exportRecipes() {
                try {
                    exportLauncher.launch("seppes-cookbook-${LocalDate.now()}.zip")
                } catch (e: ActivityNotFoundException) {
                    currentOnResult(BackupResult.ExportFailed)
                }
            }

            override fun importRecipes() {
                try {
                    // Any type: downloaded .json files are often labelled "application/octet-stream".
                    importLauncher.launch(arrayOf("*/*"))
                } catch (e: ActivityNotFoundException) {
                    currentOnResult(BackupResult.ImportFailed)
                }
            }
        }
    }
}

private object BackupFiles {
    private const val RECIPES_ENTRY = "recipes.json"
    private const val MAX_JSON_BYTES = 20 * 1024 * 1024

    suspend fun export(context: Context, uri: Uri, service: BackupService): Int {
        val data = service.export()
        withContext(Dispatchers.IO) {
            val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("Can't write file")
            ZipOutputStream(BufferedOutputStream(output)).use { zip ->
                zip.putNextEntry(ZipEntry(RECIPES_ENTRY))
                zip.write(data.json.encodeToByteArray())
                zip.closeEntry()
                data.photos.forEach { (entry, path) ->
                    val file = File(path)
                    if (file.exists()) {
                        zip.putNextEntry(ZipEntry(entry))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
        return data.recipeCount
    }

    suspend fun import(context: Context, uri: Uri, service: BackupService): ImportResult {
        val tempDir = File(context.cacheDir, "import")
        try {
            val jsonText = withContext(Dispatchers.IO) {
                tempDir.deleteRecursively()
                tempDir.mkdirs()
                val resolver = context.contentResolver
                val isZip = resolver.openInputStream(uri)?.use { input ->
                    val header = ByteArray(2)
                    input.read(header) == 2 && header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()
                } ?: error("Can't read file")

                if (isZip) {
                    var json: String? = null
                    resolver.openInputStream(uri)?.use { input ->
                        ZipInputStream(input).use { zip ->
                            var entry = zip.nextEntry
                            while (entry != null) {
                                if (!entry.isDirectory) {
                                    when {
                                        entry.name == RECIPES_ENTRY -> json = zip.readBytes().decodeToString()
                                        entry.name.startsWith("photos/") ->
                                            File(tempDir, safeName(entry.name)).outputStream().use { zip.copyTo(it) }
                                    }
                                }
                                zip.closeEntry()
                                entry = zip.nextEntry
                            }
                        }
                    }
                    json ?: error("No recipes in this file")
                } else {
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: error("Can't read file")
                    require(bytes.size <= MAX_JSON_BYTES) { "File too large" }
                    bytes.decodeToString()
                }
            }
            return service.import(jsonText) { entry ->
                val file = File(tempDir, safeName(entry))
                if (file.exists()) PhotoProcessor.import(context) { file.inputStream() } else null
            }
        } finally {
            withContext(Dispatchers.IO) { tempDir.deleteRecursively() }
        }
    }

    /** Flattens a zip entry name to a plain file name (no folders, no ".."). */
    private fun safeName(entry: String): String =
        entry.substringAfterLast('/').replace("..", "_").ifEmpty { "photo" }
}
