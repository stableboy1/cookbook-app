package io.github.stableboy1.cookbook.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import kotlinx.coroutines.launch

/**
 * The "yum" like: a bowl that fills with colour and puffs three wisps of steam when you
 * like something (the heart stays for your own Favorites). [count] rolls beside it.
 * Same button shape and padding as the comment button next to it, so the two line up.
 */
@Composable
fun YumButton(
    liked: Boolean,
    count: Int,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
) {
    TextButton(onClick = onClick, modifier = modifier, contentPadding = contentPadding) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            YumIcon(liked, contentDescription, size)
            if (count > 0) AnimatedCount(count, Modifier.padding(start = 6.dp))
        }
    }
}

/** Just the bowl (24 × 24 like a Material icon, drawn in the same box so it lines up). */
@Composable
fun YumIcon(liked: Boolean, contentDescription: String?, size: Dp = 24.dp, likedColor: Color = LocalAccent.current) {
    val pop = remember { Animatable(1f) }
    val steam = remember { Animatable(if (liked) 1f else 0f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(liked) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        if (liked) {
            launch {
                steam.snapTo(0f)
                steam.animateTo(1f, tween(900))
            }
            pop.animateTo(1.3f, tween(110))
            pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        } else {
            steam.snapTo(0f)
            pop.animateTo(0.85f, tween(90))
            pop.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
        }
    }
    val idle = MaterialTheme.colorScheme.onSurfaceVariant
    // Without steam the bowl sits in the middle of its box (level with the comment bubble);
    // when liked it settles a little lower to make room for the steam.
    val drop by animateFloatAsState(if (liked) 0f else -2.5f, tween(Motion.SHORT))
    val tint by animateColorAsState(if (liked) likedColor else idle, tween(Motion.SHORT))
    val bowl = remember {
        // Centred like the comment bubble beside it, with room for the steam above.
        Path().apply {
            moveTo(3f, 9.5f)
            lineTo(21f, 9.5f)
            cubicTo(21f, 15f, 17f, 18f, 12f, 18f)
            cubicTo(7f, 18f, 3f, 15f, 3f, 9.5f)
            close()
        }
    }
    val a11y = Modifier.semantics {
        if (contentDescription != null) this.contentDescription = contentDescription
        role = Role.Image
    }
    Canvas(Modifier.size(size).then(a11y)) {
        val unit = this.size.minDimension / 24f
        scale(unit, unit, pivot = Offset.Zero) {
            val stroke = Stroke(width = 2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            // Three wisps rise one after another, then stay while it's liked.
            if (liked) {
                for (i in 0..2) {
                    val p = ((steam.value - i * 0.15f) / 0.7f).coerceIn(0f, 1f)
                    if (p <= 0f) continue
                    val x = 8f + i * 4f
                    val wisp = Path().apply {
                        moveTo(x, 7f)
                        cubicTo(x - 1.8f, 5.5f, x + 1.8f, 3.7f, x, 1.7f)
                    }
                    translate(top = (1f - p) * 3f) {
                        drawPath(wisp, tint.copy(alpha = tint.alpha * p), style = stroke)
                    }
                }
            }
            translate(top = drop) {
                scale(pop.value, pop.value, pivot = Offset(12f, 14f)) {
                    if (liked) drawPath(bowl, tint, style = Fill)
                    drawPath(bowl, tint, style = stroke)
                    drawLine(tint, Offset(9f, 20f), Offset(15f, 20f), strokeWidth = 2f, cap = StrokeCap.Round)
                }
            }
        }
    }
}
