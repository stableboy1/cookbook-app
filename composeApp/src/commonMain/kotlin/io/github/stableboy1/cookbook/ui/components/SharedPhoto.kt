package io.github.stableboy1.cookbook.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.ResizeMode.Companion.scaleToBounds
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Set around the NavHost, so a recipe photo can grow from its Home card into the recipe page. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransition = compositionLocalOf<SharedTransitionScope?> { null }

/** Set by each screen of the NavHost (its enter/exit animation). */
val LocalNavAnimation = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** True while the page follows a finger back (web app): then it slides as a whole, photo included. */
val LocalSwipingBack = compositionLocalOf { false }

/** True while Home switches between its grids and the list. */
val LocalSwitchingLayout = compositionLocalOf { false }

/** Which corners of the photo are rounded on a Home card. */
enum class CardCorners(val topLeft: Boolean, val topRight: Boolean, val bottomLeft: Boolean, val bottomRight: Boolean) {
    TOP(true, true, false, false),
    ALL(true, true, true, true),
    LEFT(true, false, true, false),
    ;

    companion object {
        /** The corners of the layout Home shows now: the recipe page flies to and from those. */
        var onHome = TOP
    }
}

private const val FLIGHT = 400
private val CORNER = 16.dp

/**
 * The photo of recipe [recipeId]: Home and the recipe page share it while navigating. No-op elsewhere.
 * It flies above both screens, so it brings its own rounded corners: square on the page ([card] null),
 * rounded on the way, and exactly the card's corners on Home.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedRecipePhoto(recipeId: Long, card: CardCorners? = null): Modifier {
    if (LocalSwipingBack.current) return this
    val shared = LocalSharedTransition.current ?: return this
    val anim = LocalNavAnimation.current ?: return this
    val switching = LocalSwitchingLayout.current
    // 0 = on the recipe page, 1 = on the Home card.
    val toCard = anim.transition.animateFloat({ tween(FLIGHT, easing = LinearEasing) }, label = "photo corners") { state ->
        if ((state == EnterExitState.Visible) == (card != null)) 1f else 0f
    }
    val clip = remember(toCard, card, switching) { PhotoClip(toCard, card, switching) }
    val arriving = anim.transition.targetState == EnterExitState.Visible
    return with(shared) {
        this@sharedRecipePhoto.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "recipe-photo-$recipeId"),
            animatedVisibilityScope = anim,
            // The arriving photo fades in on top; the leaving one stays solid below it, so nothing shines through.
            enter = fadeIn(tween(220, delayMillis = 80)),
            exit = ExitTransition.None,
            boundsTransform = { _, _ -> tween(FLIGHT, easing = FastOutSlowInEasing) },
            resizeMode = scaleToBounds(ContentScale.Crop),
            clipInOverlayDuringTransition = clip,
            zIndexInOverlay = if (arriving) 1f else 0f,
        )
    }
}

/** Rounds the flying photo: round early on the way to a card, and square corners only at the very end. */
@OptIn(ExperimentalSharedTransitionApi::class)
private class PhotoClip(
    private val toCard: State<Float>,
    private val card: CardCorners?,
    private val switching: Boolean,
) : SharedTransitionScope.OverlayClip {
    private val path = Path()

    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val full = with(density) { CORNER.toPx() }
        val progress = toCard.value
        val round = if (switching) full else full * (progress / 0.35f).coerceIn(0f, 1f)
        val square = if (switching) full else round * ((1f - progress) / 0.35f).coerceIn(0f, 1f)
        val corners = card ?: CardCorners.onHome
        fun radius(rounded: Boolean) = CornerRadius(if (rounded) round else square)
        path.reset()
        path.addRoundRect(
            RoundRect(
                bounds,
                topLeft = radius(corners.topLeft),
                topRight = radius(corners.topRight),
                bottomRight = radius(corners.bottomRight),
                bottomLeft = radius(corners.bottomLeft),
            ),
        )
        return path
    }
}

/** Any element that should move between two layouts of the same screen (e.g. a title in grid and list view). */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedElement(key: String): Modifier {
    val shared = LocalSharedTransition.current ?: return this
    val anim = LocalNavAnimation.current ?: return this
    return with(shared) {
        this@sharedElement.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = anim,
        )
    }
}
