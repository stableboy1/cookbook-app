package io.github.stableboy1.cookbook.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Pops in with a little bounce when [animate] is true the first time it is shown
 * (for example a tag you just added). Things already there when the screen opened stay still.
 */
@Composable
fun Modifier.popIn(animate: Boolean): Modifier {
    val scale = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (animate) scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

/** The recipe that was just added, so Home can show where it landed. */
object JustSaved {
    var recipeId by mutableStateOf<Long?>(null)
}

/**
 * On the card of the recipe that was just added: it settles in with a small bounce and a sage
 * ring that fades away, then it is a normal card again.
 */
@Composable
fun Modifier.justSavedGlow(recipeId: Long, shape: Shape): Modifier {
    if (JustSaved.recipeId != recipeId) return this
    val ring = remember { Animatable(1f) }
    val scale = remember { Animatable(0.9f) }
    LaunchedEffect(Unit) {
        launch { scale.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow)) }
        ring.animateTo(1f, tween(900))
        ring.animateTo(0f, tween(900, easing = FastOutSlowInEasing))
        JustSaved.recipeId = null
    }
    val color = MaterialTheme.colorScheme.primary
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
        .border(3.dp, color.copy(alpha = ring.value), shape)
}

/**
 * Text that rolls like a counter when it changes: up when [up] is true, down otherwise.
 * Used for amounts when you scale a recipe.
 */
@Composable
fun RollingText(
    text: String,
    up: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    fontWeight: FontWeight? = null,
    color: Color = Color.Unspecified,
    textDecoration: TextDecoration? = null,
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMediumLow)) { if (up) it else -it } + fadeIn(tween(Motion.SHORT)))
                .togetherWith(slideOutVertically(tween(Motion.SHORT)) { if (up) -it else it } + fadeOut(tween(Motion.SHORT)))
        },
        modifier = modifier,
    ) { value ->
        Text(value, style = style, fontWeight = fontWeight, color = color, textDecoration = textDecoration)
    }
}
