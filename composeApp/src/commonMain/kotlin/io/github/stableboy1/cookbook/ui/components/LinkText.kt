package io.github.stableboy1.cookbook.ui.components

import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.Color

private val urlPattern = Regex("""https?://[^\s<>"]+""")

/** [text] with every web address turned into a tappable link (e.g. the source of an imported recipe). */
@Composable
fun linkified(text: String): AnnotatedString {
    val color = LocalAccent.current
    return remember(text, color) { linkify(text, color) }
}

fun linkify(text: String, color: Color): AnnotatedString = buildAnnotatedString {
    var at = 0
    for (match in urlPattern.findAll(text)) {
        // A sentence's closing punctuation isn't part of the address.
        val url = match.value.trimEnd('.', ',', ')', ';', ':', '!', '?')
        append(text.substring(at, match.range.first))
        withLink(
            LinkAnnotation.Url(
                url,
                TextLinkStyles(SpanStyle(color = color, textDecoration = TextDecoration.Underline)),
            ),
        ) { append(url) }
        at = match.range.first + url.length
    }
    append(text.substring(at))
}
