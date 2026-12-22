package io.github.stableboy1.cookbook.ui.components

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.outlined.Schedule
import io.github.stableboy1.cookbook.resources.time_hours
import io.github.stableboy1.cookbook.resources.time_minutes
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.difficulty_easy
import io.github.stableboy1.cookbook.resources.difficulty_hard
import io.github.stableboy1.cookbook.resources.difficulty_medium
import io.github.stableboy1.cookbook.resources.feed_in_cookbook
import io.github.stableboy1.cookbook.resources.feed_save
import io.github.stableboy1.cookbook.resources.rating_set
import io.github.stableboy1.cookbook.resources.vegetarian
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The small green leaf that marks a vegetarian recipe. */
@Composable
fun VegetarianMark(modifier: Modifier = Modifier, size: Dp = 20.dp) {
    Icon(
        Icons.Filled.Eco,
        contentDescription = stringResource(Res.string.vegetarian),
        tint = Color(0xFF4E8A4F),
        modifier = modifier.size(size),
    )
}

fun difficultyLabel(level: Int?): StringResource? = when (level) {
    1 -> Res.string.difficulty_easy
    2 -> Res.string.difficulty_medium
    3 -> Res.string.difficulty_hard
    else -> null
}

/**
 * Five stars. With [onRate], tapping a star sets that rating; tapping the current one clears it.
 * The tapped star pops like the heart does. [touchWidth] is the room each star takes.
 */
@Composable
fun StarRating(rating: Int?, onRate: ((Int?) -> Unit)?, modifier: Modifier = Modifier, size: Dp = 28.dp, touchWidth: Dp = 48.dp) {
    val color = Color(0xFFD9A441)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        for (n in 1..5) {
            val filled = (rating ?: 0) >= n
            val icon = @Composable {
                PopIcon(
                    on = filled,
                    onIcon = Icons.Filled.Star,
                    offIcon = Icons.Outlined.StarOutline,
                    tint = if (filled) color else MaterialTheme.colorScheme.onSurfaceVariant,
                    contentDescription = stringResource(Res.string.rating_set, n),
                    size = size,
                )
            }
            if (onRate != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(touchWidth, 48.dp).clip(CircleShape)
                        .clickable(role = Role.Button) { onRate(if (rating == n) null else n) },
                ) { icon() }
            } else {
                icon()
            }
        }
    }
}

@Composable
private fun PopIcon(
    on: Boolean,
    onIcon: androidx.compose.ui.graphics.vector.ImageVector,
    offIcon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    contentDescription: String,
    size: Dp,
) {
    val scale = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(on) {
        if (first[0]) {
            first[0] = false
        } else if (on) {
            scale.animateTo(1.3f, tween(Motion.SHORT / 2))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        }
    }
    Icon(
        if (on) onIcon else offIcon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(size).graphicsLayer { scaleX = scale.value; scaleY = scale.value },
    )
}

/**
 * "Save to my cookbook": shows a spinner while saving, then turns into a tick that pops in
 * ("In your cookbook") instead of a message.
 */
@Composable
fun SaveToCookbookButton(saving: Boolean, saved: Boolean, onSave: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onSave, enabled = !saving && !saved, shape = MaterialTheme.shapes.large, modifier = modifier) {
        AnimatedContent(
            targetState = when {
                saved -> 2
                saving -> 1
                else -> 0
            },
            transitionSpec = { (fadeIn(tween(Motion.SHORT)) + scaleIn(initialScale = 0.6f)) togetherWith fadeOut(tween(Motion.SHORT / 2)) },
            label = "save",
        ) { state ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                when (state) {
                    1 -> CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    2 -> Icon(Icons.Outlined.Check, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(18.dp))
                    else -> Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Text(
                    stringResource(if (state == 2) Res.string.feed_in_cookbook else Res.string.feed_save),
                    modifier = Modifier.padding(start = 6.dp),
                    color = if (state == 2) LocalAccent.current else Color.Unspecified,
                )
            }
        }
    }
}

/**
 * A short, one-off burst of little dots around [content], each time [trigger] goes up
 * (e.g. after posting "I made this"). Nothing is drawn while idle.
 */
@Composable
fun Burst(trigger: Int, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val progress = remember { Animatable(1f) }
    val seen = remember { intArrayOf(trigger) }
    LaunchedEffect(trigger) {
        if (trigger > seen[0]) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        }
        seen[0] = trigger
    }
    val colors = listOf(Color(0xFF2F5D3A), Color(0xFFD9A441), Color(0xFFC9674A), Color(0xFF6E9A62), Color(0xFFE3C07A))
    Box(modifier, contentAlignment = Alignment.Center) {
        content()
        if (progress.value < 1f) {
            Canvas(Modifier.matchParentSize()) {
                val p = progress.value
                val centre = Offset(size.width / 2, size.height / 2)
                for (i in 0 until 12) {
                    val angle = i / 12.0 * 2 * PI
                    val reach = (size.minDimension * 0.6f + (i % 3) * 10.dp.toPx()) * p
                    val pos = centre + Offset((cos(angle) * reach * 1.4f).toFloat(), (sin(angle) * reach).toFloat())
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = 1f - p),
                        radius = (if (i % 2 == 0) 5.dp else 3.5.dp).toPx(),
                        center = pos,
                    )
                }
            }
        }
    }
}

/** "45 min", "1 h", "1 h 15 min". */
@Composable
fun formatMinutes(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> stringResource(Res.string.time_minutes, m)
        m == 0 -> stringResource(Res.string.time_hours, h)
        else -> stringResource(Res.string.time_hours, h) + " " + stringResource(Res.string.time_minutes, m)
    }
}

/** A small "⏱ 45 min" pill, e.g. on a recipe photo. */
@Composable
fun TimePill(minutes: Int, modifier: Modifier = Modifier) {
    androidx.compose.material3.Surface(
        shape = androidx.compose.foundation.shape.CircleShape,
        color = Color.Black.copy(alpha = 0.55f),
        contentColor = Color.White,
        modifier = modifier,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) {
            Icon(androidx.compose.material.icons.Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(13.dp))
            Text(
                formatMinutes(minutes),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
    }
}
