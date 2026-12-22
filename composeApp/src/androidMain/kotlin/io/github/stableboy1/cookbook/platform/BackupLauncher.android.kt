package io.github.stableboy1.cookbook.platform

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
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
import io.github.stableboy1.cookbook.data.ExportData
import io.github.stableboy1.cookbook.data.ImportResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

@Composable
actual fun rememberBackupLauncher(service: BackupService, onResult: (BackupResult) -> Unit): BackupLauncher {
    val activityContext = LocalContext.current
    val context = activityContext.applicationContext
    val scope = rememberCoroutineScope()
    val currentOnResult by rememberUpdatedState(onResult)

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = try {
                BackupResult.Exported(BackupFiles.export(context, uri, service).also { service.backedUp() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                BackupResult.ExportFailed
            }
            currentOnResult(result)
        }
    }

    fun importUri(uri: Uri) {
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

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importUri(uri)
    }

    return remember(exportLauncher, importLauncher, activityContext) {
        object : BackupLauncher {
            override fun exportRecipes() {
                try {
                    exportLauncher.launch(BackupFiles.backupFileName())
                } catch (e: ActivityNotFoundException) {
                    currentOnResult(BackupResult.ExportFailed)
                }
            }

            override fun shareBackup(subject: String, body: suspend (recipeCount: Int) -> String, chooserTitle: String) {
                scope.launch {
                    val opened = try {
                        val (file, count) = BackupFiles.exportToShareFile(context, service)
                        val uri = shareUri(context, file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/zip"
                            putExtra(Intent.EXTRA_SUBJECT, subject)
                            putExtra(Intent.EXTRA_TEXT, body(count))
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newRawUri(null, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        startChooser(activityContext, intent, chooserTitle)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        false
                    }
                    if (opened) service.backedUp() else currentOnResult(BackupResult.ExportFailed)
                }
            }

            override fun importFrom(fileRef: String) = importUri(Uri.parse(fileRef))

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

internal object BackupFiles {
    private const val RECIPES_ENTRY = "recipes.json"
    private const val MAX_JSON_BYTES = 20L * 1024 * 1024

    // Far above the photos the app saves itself (1600 px JPEG).
    private const val MAX_PHOTO_BYTES = 30L * 1024 * 1024

    suspend fun export(context: Context, uri: Uri, service: BackupService): Int {
        val data = service.export()
        withContext(Dispatchers.IO) {
            val output = context.contentResolver.openOutputStream(uri, "wt") ?: error("Can't write file")
            writeZip(output, data)
        }
        return data.recipeCount
    }

    /** Writes a backup into the app's cache (share/ folder, see file_paths.xml), replacing older ones. */
    suspend fun exportToShareFile(context: Context, service: BackupService): Pair<File, Int> {
        val data = service.export()
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "share/backup")
            dir.deleteRecursively()
            dir.mkdirs()
            val file = File(dir, backupFileName())
            writeZip(file.outputStream(), data)
            file
        }
        return file to data.recipeCount
    }

    /** One recipe (with its photo) as a small backup file named after the recipe. */
    suspend fun exportRecipeToShareFile(context: Context, service: BackupService, recipeId: Long, title: String): File {
        val data = service.export(recipeId)
        require(data.recipeCount == 1) { "Recipe not found" }
        return withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "share/recipe")
            dir.deleteRecursively()
            dir.mkdirs()
            val name = title.replace(Regex("[^\\p{L}\\p{N} ._-]"), "").trim().take(60).ifEmpty { "recipe" }
            File(dir, "$name - cookbook.zip").also { writeZip(it.outputStream(), data) }
        }
    }

    fun backupFileName() = "seppes-cookbook-${LocalDate.now()}.zip"

    private fun writeZip(output: OutputStream, data: ExportData) {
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
                                        entry.name == RECIPES_ENTRY -> json = readText(zip)
                                        entry.name.startsWith("photos/") ->
                                            File(tempDir, safeName(entry.name)).outputStream().use {
                                                copyLimited(zip, it, MAX_PHOTO_BYTES)
                                            }
                                    }
                                }
                                zip.closeEntry()
                                entry = zip.nextEntry
                            }
                        }
                    }
                    json ?: error("No recipes in this file")
                } else {
                    resolver.openInputStream(uri)?.use { readText(it) } ?: error("Can't read file")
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

    /** The recipes file as text, without the invisible mark some editors (Notepad) put in front. */
    private fun readText(input: InputStream): String {
        val bytes = ByteArrayOutputStream()
        copyLimited(input, bytes, MAX_JSON_BYTES)
        return bytes.toByteArray().decodeToString().removePrefix("\uFEFF")
    }

    /**
     * Like copyTo, but gives up above [limit] bytes: files come from other people (WhatsApp, mail),
     * and a zip can unpack to far more than its own size.
     */
    private fun copyLimited(input: InputStream, output: OutputStream, limit: Long) {
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            require(total <= limit) { "File too large" }
            output.write(buffer, 0, read)
        }
    }

    /** Flattens a zip entry name to a plain file name (no folders, no ".."). */
    private fun safeName(entry: String): String =
        entry.substringAfterLast('/').replace("..", "_").ifEmpty { "photo" }
}
