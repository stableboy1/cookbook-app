package io.github.stableboy1.cookbook.ui.edit

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import io.github.stableboy1.cookbook.ui.components.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Size as CoilSize
import coil3.compose.rememberAsyncImagePainter
import io.github.stableboy1.cookbook.platform.CropRect
import io.github.stableboy1.cookbook.platform.cropPhoto
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.cancel
import io.github.stableboy1.cookbook.resources.photo_adjust_hint
import io.github.stableboy1.cookbook.resources.photo_adjust_title
import io.github.stableboy1.cookbook.resources.photo_use
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max

/** Same shape as the photo on the recipe page, so what you frame here is what you see there. */
private const val FRAME_RATIO = 4f / 3f
private const val MAX_ZOOM = 5f

/**
 * Full-screen "pinch to zoom, drag to move" framing for a new photo.
 * [onDone] gets the path of the cropped copy; [onCancel] keeps the photo as it is.
 */
@Composable
fun PhotoCropDialog(
    path: String,
    onDone: (String) -> Unit,
    onCancel: () -> Unit,
    frameRatio: Float = FRAME_RATIO,
    round: Boolean = false,
    hint: StringResource = Res.string.photo_adjust_hint,
) {
    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Explicit size: load the whole photo (max 1600 px) before it's drawn, to know its shape.
        val context = LocalPlatformContext.current
        val request = remember(path) { ImageRequest.Builder(context).data(path).size(CoilSize.ORIGINAL).build() }
        val painter = rememberAsyncImagePainter(request)
        val state by painter.state.collectAsState()
        var zoom by remember { mutableFloatStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        var saving by remember { mutableStateOf(false) }
        // Written while drawing the frame, read when "Use photo" is tapped (not UI state).
        val crop = remember { arrayOfNulls<CropRect>(1) }
        val scope = rememberCoroutineScope()

        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize().background(Color(0xFF151513)).safeDrawingPadding().padding(16.dp),
        ) {
            Text(stringResource(Res.string.photo_adjust_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
            Text(stringResource(hint), style = MaterialTheme.typography.bodyMedium, color = Color(0xFFCFC8BC))
            // The frame fits in the space between the texts and the buttons, so in landscape (iPad,
            // tablets) it doesn't grow past the screen and push the buttons away.
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val wide = maxWidth / maxHeight > frameRatio
            BoxWithConstraints(
                Modifier
                    .aspectRatio(frameRatio, matchHeightConstraintsFirst = wide)
                    .clipToBounds()
                    .border(2.dp, Color.White.copy(alpha = 0.8f), if (round) CircleShape else MaterialTheme.shapes.medium),
            ) {
                val density = LocalDensity.current
                val frameW = constraints.maxWidth.toFloat()
                val frameH = constraints.maxHeight.toFloat()
                val image = (state as? AsyncImagePainter.State.Success)?.painter?.intrinsicSize
                if (image == null || image.width <= 0f || image.height <= 0f) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
                    return@BoxWithConstraints
                }
                // "Cover" the frame at zoom 1, like the recipe page does.
                val baseScale = max(frameW / image.width, frameH / image.height)
                val shownW = image.width * baseScale * zoom
                val shownH = image.height * baseScale * zoom
                fun clamp(o: Offset, w: Float, h: Float) = Offset(
                    o.x.coerceIn(-(w - frameW) / 2f, (w - frameW) / 2f),
                    o.y.coerceIn(-(h - frameH) / 2f, (h - frameH) / 2f),
                )
                // Visible part of the photo, as fractions of its size.
                val left = ((shownW - frameW) / 2f - offset.x) / shownW
                val top = ((shownH - frameH) / 2f - offset.y) / shownH
                crop[0] = CropRect(left, top, frameW / shownW, frameH / shownH)

                Image(
                    painter = painter,
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .requiredSize(with(density) { shownW.toDp() }, with(density) { shownH.toDp() })
                        .graphicsLayer {
                            translationX = offset.x
                            translationY = offset.y
                        },
                )
                Box(
                    Modifier.fillMaxSize().pointerInput(image) {
                        detectTransformGestures { _, pan, gestureZoom, _ ->
                            val newZoom = (zoom * gestureZoom).coerceIn(1f, MAX_ZOOM)
                            val w = image.width * baseScale * newZoom
                            val h = image.height * baseScale * newZoom
                            zoom = newZoom
                            offset = clamp(offset + pan, w, h)
                        }
                    },
                )
            }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = onCancel,
                    enabled = !saving,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(56.dp),
                ) { Text(stringResource(Res.string.cancel)) }
                Button(
                    onClick = {
                        val rect = crop[0] ?: return@Button
                        saving = true
                        scope.launch {
                            val result = cropPhoto(path, rect)
                            saving = false
                            if (result != null) onDone(result) else onCancel()
                        }
                    },
                    enabled = !saving && state is AsyncImagePainter.State.Success,
                    modifier = Modifier.weight(1f).height(56.dp),
                ) {
                    Icon(Icons.Outlined.Check, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.photo_use))
                }
            }
        }
    }
}
