package io.github.stableboy1.cookbook.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage

private val avatarColors = listOf(
    Color(0xFF8A5A2B), Color(0xFF4F6B33), Color(0xFFB5452F), Color(0xFF2F5F7A), Color(0xFF6B5E4B), Color(0xFF7A3F6B),
)

/** Round profile picture, or the first letter of the name on a warm colour. */
@Composable
fun Avatar(name: String, url: String?, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    val color = avatarColors[(name.lowercase().hashCode() and 0x7fffffff) % avatarColors.size]
    Box(modifier.size(size).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(
            name.trim().take(1).uppercase(),
            color = Color.White,
            style = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = (size.value * 0.42f).sp),
        )
        if (url != null) {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}
