package io.github.stableboy1.cookbook.ui.welcome

import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.welcome_body_1
import io.github.stableboy1.cookbook.resources.welcome_body_2
import io.github.stableboy1.cookbook.resources.welcome_body_3
import io.github.stableboy1.cookbook.resources.welcome_body_4
import io.github.stableboy1.cookbook.resources.welcome_done
import io.github.stableboy1.cookbook.resources.welcome_next
import io.github.stableboy1.cookbook.resources.welcome_skip
import io.github.stableboy1.cookbook.resources.welcome_title_1
import io.github.stableboy1.cookbook.resources.welcome_title_2
import io.github.stableboy1.cookbook.resources.welcome_title_3
import io.github.stableboy1.cookbook.resources.welcome_title_4
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private class WelcomePage(val icon: ImageVector, val title: StringResource, val body: StringResource)

private val pages = listOf(
    WelcomePage(Icons.AutoMirrored.Outlined.MenuBook, Res.string.welcome_title_1, Res.string.welcome_body_1),
    WelcomePage(Icons.Outlined.AddLink, Res.string.welcome_title_2, Res.string.welcome_body_2),
    WelcomePage(Icons.Outlined.Timer, Res.string.welcome_title_3, Res.string.welcome_body_3),
    WelcomePage(Icons.Outlined.CalendarMonth, Res.string.welcome_title_4, Res.string.welcome_body_4),
)

/**
 * A short welcome tour (four swipeable cards) over the whole app: shown once in a new cookbook,
 * and again from Settings. [onDone] is called by Skip and by the last button.
 */
@Composable
fun WelcomeTour(onDone: () -> Unit) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.lastIndex
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            // Taps never reach the app underneath.
            .clickable(interactionSource = MutableInteractionSource(), indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize().widthIn(max = 560.dp).safeDrawingPadding().padding(vertical = 16.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDone, enabled = !last) {
                    Text(if (last) "" else stringResource(Res.string.welcome_skip))
                }
            }
            HorizontalPager(pager, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
                Page(pages[index])
            }
            Dots(count = pages.size, current = pager.currentPage)
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { if (last) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(56.dp),
            ) {
                Text(stringResource(if (last) Res.string.welcome_done else Res.string.welcome_next))
            }
        }
    }
}

@Composable
private fun Page(page: WelcomePage) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp),
    ) {
        // The icon floats gently in a soft sage circle, a few times, then rests
        // (an endless animation keeps Android's UI test tools from ever reading the screen).
        val float = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            repeat(3) {
                float.animateTo(-4f, tween(900))
                float.animateTo(4f, tween(1800))
            }
            float.animateTo(0f, tween(900))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(148.dp)
                .graphicsLayer { translationY = float.value * density }
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        ) {
            Icon(page.icon, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(68.dp))
        }
        Spacer(Modifier.height(36.dp))
        Text(
            stringResource(page.title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(page.body),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Dots(count: Int, current: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { i ->
            val width by animateDpAsState(if (i == current) 24.dp else 8.dp)
            val color by animateColorAsState(
                if (i == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            )
            Box(Modifier.height(8.dp).size(width = width, height = 8.dp).background(color, CircleShape))
        }
    }
}
