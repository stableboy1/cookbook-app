package io.github.stableboy1.cookbook.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.photo_close
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * A photo on a black, full screen: pinch or double-tap to zoom, drag to look around,
 * tap the cross (or Back) to close.
 */
@Composable
fun FullScreenPhoto(model: Any?, contentDescription: String?, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var scale by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale == 1f) Offset.Zero else offset + pan
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { tap ->
                        if (scale > 1f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                            // Zoom in on the tapped spot.
                            offset = (Offset(size.width / 2f, size.height / 2f) - tap) * 1.5f
                        }
                    })
                },
        ) {
            AsyncImage(
                model = model,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                },
            )
            IconButton(
                onClick = onDismiss,
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.5f), contentColor = Color.White),
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(12.dp),
            ) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(Res.string.photo_close))
            }
        }
    }
}

/**
 * A Feed photo: tap opens it full screen, double-tap likes it with a bowl that pops up
 * over the photo (double-tapping again never takes the like back).
 */
@Composable
fun LikeablePhoto(
    model: Any?,
    contentDescription: String?,
    liked: Boolean,
    onLike: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var viewer by remember { mutableStateOf(false) }
    var pops by remember { mutableIntStateOf(0) }
    val pop = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        modifier.pointerInput(liked) {
            detectTapGestures(
                onTap = { viewer = true },
                onDoubleTap = {
                    if (!liked) onLike()
                    pops++
                    scope.launch {
                        pop.snapTo(0f)
                        pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 400f))
                        pop.animateTo(0f, tween(Motion.MEDIUM, delayMillis = 350))
                    }
                },
            )
        },
    ) {
        ShimmerImage(model = model, contentDescription = contentDescription, modifier = Modifier.fillMaxSize())
        if (pops > 0) {
            Box(
                Modifier.align(Alignment.Center).graphicsLayer {
                    val p = pop.value
                    alpha = p.coerceIn(0f, 1f)
                    scaleX = 0.4f + 0.8f * p
                    scaleY = 0.4f + 0.8f * p
                },
            ) {
                YumIcon(liked = true, contentDescription = null, size = 96.dp, likedColor = Color.White)
            }
        }
    }
    if (viewer) FullScreenPhoto(model, contentDescription) { viewer = false }
}

/** A photo that opens full screen when tapped. */
@Composable
fun TappablePhoto(model: Any?, contentDescription: String?, modifier: Modifier = Modifier) {
    var viewer by remember { mutableStateOf(false) }
    ShimmerImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier.pointerInput(model) { detectTapGestures(onTap = { viewer = true }) },
    )
    if (viewer) FullScreenPhoto(model, contentDescription) { viewer = false }
}
