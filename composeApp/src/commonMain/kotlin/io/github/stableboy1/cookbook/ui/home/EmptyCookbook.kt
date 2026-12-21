package io.github.stableboy1.cookbook.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.home_empty_body
import io.github.stableboy1.cookbook.resources.home_empty_demo
import io.github.stableboy1.cookbook.resources.home_empty_title
import io.github.stableboy1.cookbook.resources.home_empty_web
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.stringResource

/** First start: a little open cookbook (gently floating, steam rising) and two easy ways in. */
@Composable
internal fun EmptyCookbook(onTryDemo: () -> Unit, onImportLink: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 16.dp),
    ) {
        OpenBook(Modifier.size(width = 180.dp, height = 150.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(Res.string.home_empty_title),
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Res.string.home_empty_body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp),
        )
        Spacer(Modifier.height(20.dp))
        Column(Modifier.widthIn(max = 300.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = onTryDemo, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
                Text(stringResource(Res.string.home_empty_demo))
            }
            TextButton(onClick = onImportLink, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(Res.string.home_empty_web))
            }
        }
    }
}

@Composable
private fun OpenBook(modifier: Modifier) {
    val accent = LocalAccent.current
    val page = MaterialTheme.colorScheme.surfaceContainerLowest
    val lines = MaterialTheme.colorScheme.outlineVariant
    val plus = Color(0xFFD6783C)
    val t = rememberInfiniteTransition()
    val float by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse))
    val steam by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart))
    Canvas(modifier) {
        // Drawn on a 200 × 170 grid, scaled to fit.
        val unit = size.width / 200f
        scale(unit, unit, pivot = Offset.Zero) {
            val stroke = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            for (i in 0..2) {
                val p = (steam + i / 3f) % 1f
                val x = 88f + i * 12f
                val wisp = Path().apply {
                    moveTo(x, 40f)
                    cubicTo(x - 5f, 34f, x + 5f, 30f, x, 24f)
                }
                val alpha = if (p < 0.4f) p / 0.4f else (1f - p) / 0.6f
                translate(top = 6f - p * 22f) {
                    drawPath(wisp, accent.copy(alpha = 0.6f * alpha), style = Stroke(3f, cap = StrokeCap.Round))
                }
            }
            translate(top = -6f * float) {
                val left = Path().apply {
                    moveTo(100f, 62f); cubicTo(78f, 50f, 50f, 48f, 26f, 54f); lineTo(26f, 146f)
                    cubicTo(50f, 140f, 78f, 142f, 100f, 154f); close()
                }
                val right = Path().apply {
                    moveTo(100f, 62f); cubicTo(122f, 50f, 150f, 48f, 174f, 54f); lineTo(174f, 146f)
                    cubicTo(150f, 140f, 122f, 142f, 100f, 154f); close()
                }
                for (side in listOf(left, right)) {
                    drawPath(side, page, style = Fill)
                    drawPath(side, accent, style = stroke)
                }
                drawLine(accent, Offset(100f, 62f), Offset(100f, 154f), 3.5f)
                for ((y, end) in listOf(80f to 86f, 96f to 86f, 112f to 74f)) {
                    drawLine(lines, Offset(40f, y), Offset(end, y + 3f), 3f, cap = StrokeCap.Round)
                }
                drawCircle(plus, 18f, Offset(137f, 98f), style = Stroke(3.5f))
                drawLine(plus, Offset(128f, 98f), Offset(146f, 98f), 3.5f, cap = StrokeCap.Round)
                drawLine(plus, Offset(137f, 89f), Offset(137f, 107f), 3.5f, cap = StrokeCap.Round)
            }
        }
    }
}
