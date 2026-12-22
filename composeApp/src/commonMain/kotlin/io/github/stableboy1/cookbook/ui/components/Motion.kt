package io.github.stableboy1.cookbook.ui.components

import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Small motion helpers, so the app moves the same way everywhere. All of them follow the
 * phone's "Remove animations" setting.
 */
object Motion {
    /** Quick and soft: for things appearing, fading and sliding. */
    const val SHORT = 220
    const val MEDIUM = 320

    /** Pages, tabs and cooking steps pushing each other along. */
    const val PUSH = 360

    /** Quick away, long soft landing. */
    val Soft: Easing = CubicBezierEasing(0.2f, 0.7f, 0.1f, 1f)
}

/** A new screen (or a chat, or cooking mode) arrives once the old one has left: see [screenLeaves]. */
fun screenArrives(forward: Boolean): EnterTransition =
    fadeIn(tween(170, delayMillis = 80, easing = LinearEasing)) +
        slideInHorizontally(tween(300, delayMillis = 80, easing = Motion.Soft)) { if (forward) it / 12 else -it / 12 }

/** The old screen is gone before the new one shows, so you never read two at once. */
fun screenLeaves(forward: Boolean): ExitTransition =
    fadeOut(tween(90, easing = LinearEasing)) +
        slideOutHorizontally(tween(90, easing = LinearEasing)) { if (forward) -it / 28 else it / 28 }

/** Slides to [page], for a tapped tab or a Next button. */
suspend fun PagerState.slideTo(page: Int) = animateScrollToPage(page, animationSpec = tween(Motion.PUSH, easing = Motion.Soft))

/** Lets a page go on once it's dragged a quarter of the way, instead of half. */
@Composable
fun easyPageFling(state: PagerState): TargetedFlingBehavior = PagerDefaults.flingBehavior(state, snapPositionalThreshold = 0.25f)

/**
 * A heart that pops when you like something: it grows a little past its size and springs
 * back, and fills with colour. [count] (when above 0) rolls up or down beside it.
 */
@Composable
fun HeartButton(
    liked: Boolean,
    count: Int,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    likedColor: Color = MaterialTheme.colorScheme.error,
) {
    TextButton(onClick = onClick, modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HeartIcon(liked, contentDescription, size, likedColor)
            if (count > 0) {
                AnimatedCount(count, Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** Just the popping heart (for places that bring their own button). */
@Composable
fun HeartIcon(liked: Boolean, contentDescription: String?, size: Dp = 24.dp, likedColor: Color = MaterialTheme.colorScheme.error) {
    val scale = remember { Animatable(1f) }
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(liked) {
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        if (liked) {
            scale.animateTo(1.35f, tween(110))
            scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        } else {
            scale.animateTo(0.85f, tween(90))
            scale.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
        }
    }
    val tint by animateColorAsState(
        if (liked) likedColor else MaterialTheme.colorScheme.onSurfaceVariant,
        tween(Motion.SHORT),
    )
    Icon(
        if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(size).graphicsLayer {
            scaleX = scale.value
            scaleY = scale.value
        },
    )
}

/** A number that rolls up when it grows and down when it shrinks. */
@Composable
fun AnimatedCount(count: Int, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = count,
        transitionSpec = {
            val up = targetState > initialState
            (slideInVertically { if (up) it else -it } + fadeIn(tween(Motion.SHORT)))
                .togetherWith(slideOutVertically { if (up) -it else it } + fadeOut(tween(Motion.SHORT)))
        },
        modifier = modifier,
    ) { value -> Text(value.toString()) }
}
