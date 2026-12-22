package io.github.stableboy1.cookbook.ui.detail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.em
import io.github.stableboy1.cookbook.data.UnitConverter
import io.github.stableboy1.cookbook.timer.StepTimes
import io.github.stableboy1.cookbook.ui.components.LocalMetric
import io.github.stableboy1.cookbook.ui.theme.LocalAccent

private const val TIMER_ICON = "timer"

/** A step with its times ("20 min") as tap-to-start timer labels: a clock and the time on a rounded background. */
@Composable
internal fun StepText(original: String, onTime: (Int) -> Unit, style: TextStyle, modifier: Modifier = Modifier) {
    val text = if (LocalMetric.current) UnitConverter.addCelsius(original) else original
    val accent = LocalAccent.current
    val background = MaterialTheme.colorScheme.primaryContainer
    val start by rememberUpdatedState(onTime)
    val (annotated, labels) = remember(text, accent) {
        val ranges = mutableListOf<IntRange>()
        val built = buildAnnotatedString {
            var last = 0
            StepTimes.find(text).forEach { time ->
                append(text.substring(last, time.range.first))
                val from = length
                withLink(
                    LinkAnnotation.Clickable(
                        tag = "timer",
                        styles = TextLinkStyles(SpanStyle(color = accent, fontWeight = FontWeight.Bold)),
                        linkInteractionListener = { start(time.seconds) },
                    ),
                ) {
                    // Hard spaces: room inside the label, and it never breaks over two lines.
                    append('\u00A0')
                    appendInlineContent(TIMER_ICON, "\u23F1")
                    append("\u00A0" + text.substring(time.range).replace(' ', '\u00A0') + "\u00A0")
                }
                ranges += from until length
                last = time.range.last + 1
            }
            append(text.substring(last))
        }
        built to ranges
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val icon = InlineTextContent(Placeholder(1.em, 1.em, PlaceholderVerticalAlign.TextCenter)) {
        Icon(Icons.Outlined.Timer, contentDescription = null, tint = accent, modifier = Modifier.fillMaxSize())
    }
    Text(
        annotated,
        style = style,
        inlineContent = mapOf(TIMER_ICON to icon),
        onTextLayout = { layout = it },
        modifier = modifier.drawBehind {
            val result = layout ?: return@drawBehind
            // While the text changes, the layout can still be the previous one.
            if (result.layoutInput.text.text != annotated.text) return@drawBehind
            val height = style.fontSize.toPx() * 1.4f
            labels.forEach { range ->
                val firstLine = result.getLineForOffset(range.first)
                val lastLine = result.getLineForOffset(range.last)
                for (line in firstLine..lastLine) {
                    val left = if (line == firstLine) result.getHorizontalPosition(range.first, true) else result.getLineLeft(line)
                    val right = if (line == lastLine) result.getBoundingBox(range.last).right else result.getLineRight(line)
                    val middle = (result.getLineTop(line) + result.getLineBottom(line)) / 2
                    drawRoundRect(
                        background,
                        topLeft = Offset(left, middle - height / 2),
                        size = Size(right - left, height),
                        cornerRadius = CornerRadius(height / 3),
                    )
                }
            }
        },
    )
}
