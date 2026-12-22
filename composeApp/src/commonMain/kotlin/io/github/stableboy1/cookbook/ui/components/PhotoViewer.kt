package io.github.stableboy1.cookbook.ui.components

import kotlin.math.roundToInt
import kotlin.math.min
import kotlin.math.abs
import kotlinx.coroutines.coroutineScope
import io.github.stableboy1.cookbook.platform.photoDialogProperties
import io.github.stableboy1.cookbook.platform.originOnScreen
import io.github.stableboy1.cookbook.platform.PlainDialogWindow
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.alpha
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.Image
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import coil3.compose.AsyncImage
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.photo_close
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** Where a photo sits on the screen, so the full-screen photo can grow out of it and go back. */
class PhotoOrigin internal constructor(internal val corner: Dp) {
    internal var bounds = Rect.Zero

    /** The picture as it's shown already, so the big one starts at once. */
    var painter: Painter? = null

    /** Hidden while the big photo is out of its place. */
    internal var away by mutableStateOf(false)
}

/** [corner]: how round the photo's corners are (anything big = a circle). */
@Composable
fun rememberPhotoOrigin(corner: Dp = 0.dp): PhotoOrigin = remember { PhotoOrigin(corner) }

fun Modifier.photoOrigin(origin: PhotoOrigin): Modifier = this
    .onGloballyPositioned { origin.bounds = Rect(it.originOnScreen(), it.size.toSize()) }
    .graphicsLayer { alpha = if (origin.away) 0f else 1f }

/**
 * A photo on a black, full screen, growing out of its place in the page ([origin]). Pinch or
 * double-tap to zoom, drag to look around. The cross (or Back) sends it straight back to its
 * place; pulled down, it keeps going down and fades away.
 */
@Composable
fun FullScreenPhoto(model: Any?, contentDescription: String?, origin: PhotoOrigin, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    /** 0 = in its place in the page, 1 = full screen. */
    val open = remember { Animatable(0f) }
    val black = remember { Animatable(0f) }
    val zoom = remember { Animatable(1f) }
    val pan = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val pull = remember { Animatable(0f) }
    val seen = remember { Animatable(1f) }
    var photo by remember { mutableStateOf(origin.painter) }
    // The viewer's own place and size on the screen, once known.
    var place by remember { mutableStateOf<Rect?>(null) }

    fun close() {
        if (closing) return
        closing = true
        scope.launch {
            coroutineScope {
                launch { zoom.animateTo(1f, tween(ZOOM, easing = Motion.Soft)) }
                launch { pan.animateTo(Offset.Zero, tween(ZOOM, easing = Motion.Soft)) }
                launch { pull.animateTo(0f, tween(ZOOM, easing = Motion.Soft)) }
                launch { black.animateTo(0f, tween(340)) }
                launch { open.animateTo(0f, tween(FLIGHT, easing = Motion.Soft)) }
            }
            // The photo in the page is back before this one goes: no blink.
            origin.away = false
            repeat(2) { withFrameNanos {} }
            onDismiss()
        }
    }

    /** Let go after pulling down: on it goes, and the page is simply there again. */
    fun drop(further: Float) {
        if (closing) return
        closing = true
        origin.away = false
        scope.launch {
            coroutineScope {
                launch { pull.animateTo(pull.value + further, tween(320, easing = Motion.Soft)) }
                launch { seen.animateTo(0f, tween(240, easing = LinearEasing)) }
                launch { black.animateTo(0f, tween(300)) }
            }
            onDismiss()
        }
    }

    DisposableEffect(origin) { onDispose { origin.away = false } }

    Dialog(onDismissRequest = ::close, properties = photoDialogProperties()) {
        PlainDialogWindow()
        LaunchedEffect(place != null) {
            if (place == null) return@LaunchedEffect
            if (photo == null) open.snapTo(1f)
            withFrameNanos {}
            origin.away = true
            launch { black.animateTo(1f, tween(300)) }
            open.animateTo(1f, tween(FLIGHT, easing = Motion.Soft))
        }
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { place = Rect(it.originOnScreen(), it.size.toSize()) }
                .drawBehind { drawRect(Color.Black, alpha = black.value) }
                .pointerInput(Unit) {
                    val enough = 90.dp.toPx()
                    val flick = 900.dp.toPx()
                    fun limited(offset: Offset, scale: Float): Offset {
                        val x = size.width * (scale - 1f) / 2f
                        val y = size.height * (scale - 1f) / 2f
                        return Offset(offset.x.coerceIn(-x, x), offset.y.coerceIn(-y, y))
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val tracker = VelocityTracker()
                        var total = Offset.Zero
                        var pulling = false
                        var moving = false
                        while (true) {
                            val event = awaitPointerEvent()
                            if (closing || event.changes.none { it.pressed }) break
                            val several = event.changes.count { it.pressed } > 1
                            total += event.calculatePan()
                            if (!pulling && !moving) {
                                val far = total.getDistance() > viewConfiguration.touchSlop
                                if (several || (zoom.value > 1f && far)) moving = true
                                else if (far && total.y > abs(total.x)) pulling = true
                                else if (far) break
                            }
                            if (pulling) {
                                event.changes.firstOrNull { it.id == down.id }?.let { tracker.addPosition(it.uptimeMillis, it.position) }
                                val y = total.y.coerceAtLeast(0f)
                                scope.launch { pull.snapTo(y) }
                            } else if (moving) {
                                val scale = (zoom.value * event.calculateZoom()).coerceIn(1f, 5f)
                                val offset = limited(pan.value + event.calculatePan(), scale)
                                scope.launch { zoom.snapTo(scale); pan.snapTo(offset) }
                            }
                            if (pulling || moving) event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                        if (pulling && !closing) {
                            if (total.y > enough || tracker.calculateVelocity().y > flick) drop(150.dp.toPx())
                            else scope.launch { pull.animateTo(0f, tween(ZOOM, easing = Motion.Soft)) }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { tap ->
                        val zoomIn = zoom.value <= 1f
                        // Zoom in on the tapped spot.
                        val to = if (zoomIn) (Offset(size.width / 2f, size.height / 2f) - tap) * 1.5f else Offset.Zero
                        scope.launch { zoom.animateTo(if (zoomIn) 2.5f else 1f, tween(ZOOM, easing = Motion.Soft)) }
                        scope.launch { pan.animateTo(to, tween(ZOOM, easing = Motion.Soft)) }
                    })
                },
        ) {
            // Loads the photo in full size, out of sight; until then the page's own picture is shown.
            AsyncImage(
                model = model,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onSuccess = { photo = it.painter },
                modifier = Modifier.fillMaxSize().alpha(0f),
            )
            val shown = photo
            val screen = place
            if (shown != null && screen != null) {
                val from = origin.bounds.translate(-screen.topLeft)
                val full = fitted(shown.intrinsicSize, screen.size)
                Image(
                    shown,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .layout { measurable, constraints ->
                            val r = lerp(from, full, open.value)
                            val placeable = measurable.measure(Constraints.fixed(r.width.roundToInt().coerceAtLeast(1), r.height.roundToInt().coerceAtLeast(1)))
                            layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(r.left.roundToInt(), r.top.roundToInt()) }
                        }
                        .graphicsLayer {
                            val shrink = 1f - 0.06f * (pull.value / 120.dp.toPx()).coerceIn(0f, 1f)
                            scaleX = zoom.value * shrink
                            scaleY = zoom.value * shrink
                            translationX = pan.value.x
                            translationY = pan.value.y + pull.value
                            alpha = seen.value
                            val round = min(origin.corner.toPx(), min(from.width, from.height) / 2f) * (1f - open.value)
                            if (round > 0f) {
                                shape = RoundedCornerShape(round)
                                clip = true
                            }
                        },
                )
            }
            IconButton(
                onClick = ::close,
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.5f), contentColor = Color.White),
                modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding().padding(12.dp)
                    // Comes last and leaves first.
                    .graphicsLayer { alpha = ((black.value - 0.6f) / 0.4f).coerceIn(0f, 1f) * (1f - pull.value / 40.dp.toPx()).coerceIn(0f, 1f) },
            ) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(Res.string.photo_close))
            }
        }
    }
}

private const val FLIGHT = 400
private const val ZOOM = 280

/** The whole photo, as big as fits in the middle of [screen]. */
private fun fitted(photo: Size, screen: Size): Rect {
    if (photo.isUnspecified || photo.width <= 0f || photo.height <= 0f) return Rect(Offset.Zero, screen)
    val scale = min(screen.width / photo.width, screen.height / photo.height)
    val size = Size(photo.width * scale, photo.height * scale)
    return Rect(Offset((screen.width - size.width) / 2f, (screen.height - size.height) / 2f), size)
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
    val origin = rememberPhotoOrigin()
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
        ShimmerImage(model = model, contentDescription = contentDescription, onPainter = { origin.painter = it }, modifier = Modifier.fillMaxSize().photoOrigin(origin))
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
    if (viewer) FullScreenPhoto(model, contentDescription, origin) { viewer = false }
}

/** A photo that opens full screen when tapped. [corner]: how round its corners are in the page. */
@Composable
fun TappablePhoto(model: Any?, contentDescription: String?, modifier: Modifier = Modifier, corner: Dp = 0.dp) {
    val origin = rememberPhotoOrigin(corner)
    var viewer by remember { mutableStateOf(false) }
    ShimmerImage(
        model = model,
        contentDescription = contentDescription,
        onPainter = { origin.painter = it },
        modifier = modifier.photoOrigin(origin).pointerInput(model) { detectTapGestures(onTap = { viewer = true }) },
    )
    if (viewer) FullScreenPhoto(model, contentDescription, origin) { viewer = false }
}
