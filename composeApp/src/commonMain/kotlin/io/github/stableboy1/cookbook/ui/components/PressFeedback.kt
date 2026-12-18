package io.github.stableboy1.cookbook.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * Cards and big buttons sink a little while pressed, like a real tap (the web app has no
 * haptics). With a mouse or an iPad trackpad, [lift] raises them a bit when pointed at.
 * Pass the same [source] to the card or button.
 */
@Composable
fun Modifier.pressFeedback(source: InteractionSource, lift: Boolean = true): Modifier {
    val pressed by source.collectIsPressedAsState()
    val hovered by source.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    )
    val rise by animateDpAsState(if (lift && hovered && !pressed) 3.dp else 0.dp)
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
        translationY = -rise.toPx()
    }
}
