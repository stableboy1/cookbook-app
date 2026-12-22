package io.github.stableboy1.cookbook.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.add_recipe
import io.github.stableboy1.cookbook.resources.home_feed
import io.github.stableboy1.cookbook.resources.home_friends
import io.github.stableboy1.cookbook.resources.home_shopping
import io.github.stableboy1.cookbook.resources.home_week
import io.github.stableboy1.cookbook.resources.noodle_bowl
import io.github.stableboy1.cookbook.ui.components.Motion
import io.github.stableboy1.cookbook.ui.components.pressFeedback
import io.github.stableboy1.cookbook.ui.components.readableWidth
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** Hides Home's bottom while you scroll down the recipes, and brings it back when you scroll up. */
class HomeBarScroll(private val thresholdPx: Float) : NestedScrollConnection {
    var hidden by mutableStateOf(false)
        private set
    private var travelled = 0f

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        val dy = consumed.y
        if (dy != 0f) {
            // Turning around starts counting again, so a trembling finger changes nothing.
            travelled = if (travelled * dy < 0f) dy else travelled + dy
            if (travelled < -thresholdPx) hidden = true
            if (travelled > thresholdPx) hidden = false
        }
        return Offset.Zero
    }
}

private val BowlGreen = Color(0xFF3E6141)
private val BowlSize = 84.dp
private const val SMALL_BOWL = 0.76f
private val ButtonHeight = 56.dp

/** The bowl sticks out this far above the cloth. */
private val BowlAbove = 12.dp

/**
 * Home's bottom: a checked tablecloth with Week, Shopping, Feed and Friends, and the noodle bowl
 * (Add recipe) in the middle. When [hidden], only the bowl stays, smaller, in the corner.
 * Running timers always stay in view. The recipes scroll behind it.
 */
@Composable
fun HomeBar(
    hidden: Boolean,
    shoppingCount: Int,
    feedCount: Int,
    friendsCount: Int,
    onWeek: () -> Unit,
    onShopping: () -> Unit,
    onAddRecipe: () -> Unit,
    onFeed: () -> Unit,
    onFriends: () -> Unit,
    timers: @Composable () -> Unit,
) {
    val awayState = animateFloatAsState(if (hidden) 1f else 0f, tween(Motion.MEDIUM, easing = Motion.Soft))
    val clothInView by remember { derivedStateOf { awayState.value < 1f } }
    val navigation = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The phone's own bar at the bottom counts as part of the space under the buttons.
    val under = max(15.dp, navigation)
    val cloth = 11.dp + ButtonHeight + under
    val bowlBottom = under - 5.dp
    var width by remember { mutableIntStateOf(0) }
    var timersHeight by remember { mutableIntStateOf(0) }

    Box(
        Modifier
            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
            .fillMaxWidth()
            .onSizeChanged { width = it.width },
    ) {
        Column {
            Box(
                Modifier
                    .readableWidth()
                    .onSizeChanged { timersHeight = it.height }
                    .graphicsLayer { translationY = awayState.value * (cloth + BowlAbove - navigation).toPx() },
            ) { timers() }
            Box(Modifier.fillMaxWidth().height(cloth + BowlAbove), contentAlignment = Alignment.BottomCenter) {
                if (clothInView) {
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cloth)
                            .graphicsLayer { translationY = awayState.value * cloth.toPx() }
                            .checkedCloth()
                            // A tap between the buttons must not open the recipe behind the cloth.
                            .pointerInput(Unit) { detectTapGestures { } },
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.readableWidth(560.dp).padding(start = 7.dp, end = 7.dp, top = 11.dp),
                        ) {
                            BarButton(Icons.Outlined.CalendarMonth, stringResource(Res.string.home_week), 0, onWeek)
                            BarButton(Icons.Outlined.ShoppingBasket, stringResource(Res.string.home_shopping), shoppingCount, onShopping)
                            Spacer(Modifier.width(BowlSize - 6.dp))
                            BarButton(Icons.Outlined.Forum, stringResource(Res.string.home_feed), feedCount, onFeed)
                            BarButton(Icons.Outlined.People, stringResource(Res.string.home_friends), friendsCount, onFriends)
                        }
                    }
                }
            }
        }
        BowlButton(
            onClick = onAddRecipe,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bowlBottom)
                .graphicsLayer {
                    val away = awayState.value
                    val small = BowlSize.toPx() * SMALL_BOWL / 2
                    val margin = (if (timersHeight > 0) 4.dp else 16.dp).toPx()
                    val cornerY = navigation.toPx() + timersHeight + margin + small
                    translationX = away * (width / 2f - 16.dp.toPx() - small)
                    translationY = away * ((bowlBottom + BowlSize / 2).toPx() - cornerY)
                    scaleX = 1f - away * (1f - SMALL_BOWL)
                    scaleY = scaleX
                },
        )
    }
}

/** Green gingham on paper, with a sage edge along the top. */
@Composable
private fun Modifier.checkedCloth(): Modifier {
    val paper = MaterialTheme.colorScheme.surfaceContainerLow
    val sage = MaterialTheme.colorScheme.primary
    return drawBehind {
        drawRect(paper)
        val band = 12.dp.toPx()
        val check = sage.copy(alpha = 0.3f)
        var x = 0f
        while (x < size.width) {
            drawRect(check, Offset(x, 0f), Size(band, size.height))
            x += band * 2
        }
        var y = 0f
        while (y < size.height) {
            drawRect(check, Offset(0f, y), Size(size.width, band))
            y += band * 2
        }
        drawRect(sage, size = Size(size.width, 2.dp.toPx()))
    }
}

@Composable
private fun RowScope.BarButton(icon: ImageVector, label: String, count: Int, onClick: () -> Unit) {
    val press = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(25.dp),
        color = MaterialTheme.colorScheme.surfaceBright,
        contentColor = LocalAccent.current,
        shadowElevation = 2.dp,
        interactionSource = press,
        modifier = Modifier.weight(1f).height(ButtonHeight).pressFeedback(press, lift = false),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box {
                Icon(icon, contentDescription = null, modifier = Modifier.size(23.dp))
                CountBadge(count, Modifier.align(Alignment.TopStart).offset(x = 15.dp, y = (-6).dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.2).sp),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                // Narrow phones and longer words: a little smaller instead of cut off.
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 13.sp, stepSize = 0.5.sp),
                modifier = Modifier.padding(horizontal = 5.dp),
            )
        }
    }
}

/** How many things wait there; pops in with a little bounce when something new arrives. */
@Composable
private fun CountBadge(count: Int, modifier: Modifier) {
    // Keeps the last number while it shrinks away.
    var shown by remember { mutableIntStateOf(count) }
    if (count > 0) shown = count
    AnimatedVisibility(
        count > 0,
        enter = scaleIn(spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow)),
        exit = scaleOut(),
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .sizeIn(minWidth = 19.dp, minHeight = 19.dp)
                .background(LocalAccent.current, CircleShape)
                .padding(horizontal = 4.dp),
        ) {
            Text(
                if (shown > 99) "99+" else "$shown",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.surfaceBright,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/** The noodle bowl from the app icon, with a small plus: Add recipe. */
@Composable
private fun BowlButton(onClick: () -> Unit, modifier: Modifier) {
    val press = remember { MutableInteractionSource() }
    val edge = MaterialTheme.colorScheme.background
    Box(modifier.size(BowlSize).pressFeedback(press, lift = false)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .shadow(4.dp, CircleShape)
                .background(edge, CircleShape)
                .padding(4.dp)
                .clip(CircleShape)
                .background(BowlGreen)
                .clickable(interactionSource = press, indication = null, role = Role.Button, onClick = onClick),
        ) {
            Image(
                painterResource(Res.drawable.noodle_bowl),
                contentDescription = stringResource(Res.string.add_recipe),
                modifier = Modifier.size(56.dp),
            )
        }
        Icon(
            Icons.Outlined.Add,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(25.dp)
                .background(edge, CircleShape)
                .padding(2.5.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .padding(2.dp),
        )
    }
}
