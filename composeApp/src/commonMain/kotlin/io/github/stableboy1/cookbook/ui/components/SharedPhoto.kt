package io.github.stableboy1.cookbook.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/** Set around the NavHost, so a recipe photo can grow from its Home card into the recipe page. */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransition = compositionLocalOf<SharedTransitionScope?> { null }

/** Set by each screen of the NavHost (its enter/exit animation). */
val LocalNavAnimation = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** The photo of recipe [recipeId]: Home and the recipe page share it while navigating. No-op elsewhere. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedRecipePhoto(recipeId: Long): Modifier {
    val shared = LocalSharedTransition.current ?: return this
    val anim = LocalNavAnimation.current ?: return this
    return with(shared) {
        this@sharedRecipePhoto.sharedBounds(
            sharedContentState = rememberSharedContentState(key = "recipe-photo-$recipeId"),
            animatedVisibilityScope = anim,
        )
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
