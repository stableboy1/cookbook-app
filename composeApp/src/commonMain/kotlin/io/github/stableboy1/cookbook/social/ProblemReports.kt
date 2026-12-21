package io.github.stableboy1.cookbook.social

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The last few problems the app ran into, added to a problem report (never passwords or recipes). */
object AppLog {
    private const val MAX = 25
    private var lines: List<String> = emptyList()

    fun add(line: String) {
        lines = (lines + line.take(400)).takeLast(MAX)
    }

    fun recent(): List<String> = lines
}

@Serializable
internal data class NewProblemReport(
    val message: String,
    val details: String?,
    @SerialName("screenshot_path") val screenshotPath: String?,
    @SerialName("app_version") val appVersion: String,
    val platform: String,
)

@Serializable
internal data class ProblemReportRow(
    val id: String,
    val reporter: String? = null,
    val message: String,
    val details: String? = null,
    @SerialName("screenshot_path") val screenshotPath: String? = null,
    @SerialName("app_version") val appVersion: String? = null,
    val platform: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("done_at") val doneAt: String? = null,
)

/** A report as the admin's Reports list shows it. */
data class ProblemReport(
    val id: String,
    val message: String,
    val details: String?,
    val appVersion: String?,
    val platform: String?,
    val createdAt: String,
    val done: Boolean,
    /** Who sent it; null when sent without an account. */
    val reporter: Profile?,
    val screenshotUrl: String?,
    val screenshotPath: String?,
)
