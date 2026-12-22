package io.github.stableboy1.cookbook.ui.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.RamenDining
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import io.github.stableboy1.cookbook.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.welcome_social_title
import io.github.stableboy1.cookbook.resources.welcome_social_subtitle
import io.github.stableboy1.cookbook.resources.welcome_social_photos
import io.github.stableboy1.cookbook.resources.welcome_social_swap
import io.github.stableboy1.cookbook.resources.welcome_social_chat
import io.github.stableboy1.cookbook.resources.welcome_social_private
import io.github.stableboy1.cookbook.resources.welcome_social_create
import io.github.stableboy1.cookbook.resources.welcome_social_have_account
import io.github.stableboy1.cookbook.ui.theme.LocalAccent
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * For people without an account (Feed and Friends): why it's worth it, then Create account
 * or Sign in. Your own cookbook never needs an account.
 */
@Composable
internal fun SocialWelcome(onCreate: () -> Unit, onSignIn: () -> Unit, modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Three friends around a steaming bowl.
        Box(Modifier.padding(top = 24.dp).size(width = 200.dp, height = 120.dp), contentAlignment = Alignment.Center) {
            Bubble(Icons.Outlined.Groups, MaterialTheme.colorScheme.secondaryContainer, Modifier.offset(x = (-62).dp, y = 14.dp).size(64.dp))
            Bubble(Icons.Outlined.Forum, MaterialTheme.colorScheme.tertiaryContainer, Modifier.offset(x = 62.dp, y = 14.dp).size(64.dp))
            Bubble(Icons.Outlined.RamenDining, MaterialTheme.colorScheme.primary, Modifier.size(104.dp), tint = MaterialTheme.colorScheme.onPrimary)
        }
        Text(
            stringResource(Res.string.welcome_social_title),
            style = MaterialTheme.typography.headlineMedium,
            color = accent,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(Res.string.welcome_social_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Point(Icons.Outlined.PhotoCamera, Res.string.welcome_social_photos)
            Point(Icons.Outlined.RamenDining, Res.string.welcome_social_swap)
            Point(Icons.Outlined.Forum, Res.string.welcome_social_chat)
            Point(Icons.Outlined.Lock, Res.string.welcome_social_private)
        }
        Button(onClick = onCreate, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(Res.string.welcome_social_create), style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = onSignIn, modifier = Modifier.heightIn(min = 48.dp).padding(bottom = 16.dp)) {
            Text(stringResource(Res.string.welcome_social_have_account), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun Bubble(icon: ImageVector, color: androidx.compose.ui.graphics.Color, modifier: Modifier, tint: androidx.compose.ui.graphics.Color = LocalAccent.current) {
    Surface(shape = CircleShape, color = color, shadowElevation = 2.dp, modifier = modifier) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.fillMaxSize(0.5f))
        }
    }
}

@Composable
private fun Point(icon: ImageVector, text: StringResource) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(40.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = LocalAccent.current, modifier = Modifier.size(22.dp))
            }
        }
        Text(stringResource(text), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
