package io.github.stableboy1.cookbook.platform

import androidx.compose.runtime.Composable

/** Shows [content] in the given language ("en", "nl"), whatever the phone's language is. */
@Composable
expect fun ProvideAppLanguage(languageCode: String, content: @Composable () -> Unit)

/** The installed version, e.g. "0.1.42". */
@Composable
expect fun rememberAppVersion(): String
