package io.github.stableboy1.cookbook.ui.detail

import kotlinx.coroutines.delay
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.stableboy1.cookbook.data.Recipe
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.cooked_close
import io.github.stableboy1.cookbook.resources.cooked_enjoy
import io.github.stableboy1.cookbook.resources.cooked_how_was_it
import io.github.stableboy1.cookbook.resources.cooked_times
import io.github.stableboy1.cookbook.ui.components.AnimatedCount
import io.github.stableboy1.cookbook.ui.components.RecipeImage
import io.github.stableboy1.cookbook.ui.components.StarRating
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * After the last step of cooking mode: the dish steams, a few herb leaves drift down, and the
 * "times cooked" count rolls up. A quick star rating, then back to the recipe.
 * Every movement runs a few times and then rests (endless motion keeps UI tests from reading the screen).
 */
@Composable
internal fun CookedSheet(recipe: Recipe, timesCooked: Int, onRate: (Int?) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val leaves = remember { Animatable(0f) }
    val steam = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { leaves.animateTo(1f, tween(2600, easing = LinearEasing)) }
        steam.animateTo(3f, tween(4800, easing = LinearEasing))
    }
    val leafA = MaterialTheme.colorScheme.primary
    val leafB = leafA.copy(alpha = 0.55f)
    Surface(
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 12.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box {
            // Herb leaves falling softly, each with its own sway and spin.
            Canvas(Modifier.matchParentSize()) {
                val t = leaves.value
                if (t <= 0f || t >= 1f) return@Canvas
                val spots = listOf(0.18f, 0.36f, 0.62f, 0.8f, 0.28f, 0.52f, 0.72f)
                spots.forEachIndexed { i, x ->
                    val local = ((t * 1.4f) - i * 0.06f).coerceIn(0f, 1f)
                    if (local <= 0f || local >= 1f) return@forEachIndexed
                    val y = local * size.height
                    val sway = sin(local * PI.toFloat() * 3 + i) * 18.dp.toPx()
                    rotate(local * 300f + i * 40f, pivot = Offset(x * size.width + sway, y)) {
                        drawOval(
                            color = if (i % 2 == 0) leafA else leafB,
                            topLeft = Offset(x * size.width + sway - 7.dp.toPx(), y - 4.dp.toPx()),
                            size = Size(14.dp.toPx(), 8.dp.toPx()),
                            alpha = 1f - local * 0.6f,
                        )
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 20.dp),
            ) {
                Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.size(width = 150.dp, height = 168.dp)) {
                    // Three wisps of steam rising above the dish.
                    val wisp = MaterialTheme.colorScheme.outline
                    Canvas(Modifier.fillMaxSize()) {
                        val s = steam.value
                        if (s <= 0f || s >= 3f) return@Canvas
                        for (k in 0..2) {
                            val phase = ((s + k / 3f) % 1f)
                            val alpha = sin(phase * PI.toFloat()) * 0.8f
                            val x = size.width * (0.35f + k * 0.15f)
                            val top = 34.dp.toPx() - phase * 22.dp.toPx()
                            drawLine(wisp.copy(alpha = alpha), Offset(x, top + 26.dp.toPx()), Offset(x + sin(phase * 6f) * 4.dp.toPx(), top), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                        }
                    }
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(132.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            RecipeImage(recipe.photoPath, contentDescription = null, modifier = Modifier.size(104.dp).clip(CircleShape))
                        }
                    }
                }
                Text(stringResource(Res.string.cooked_enjoy), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                // The number rolls up from the last count, a moment after the sheet is in.
                var shown by remember { mutableStateOf(if (timesCooked > 1) timesCooked - 1 else timesCooked.coerceAtLeast(1)) }
                LaunchedEffect(timesCooked) {
                    delay(700)
                    shown = timesCooked
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val count = shown
                    val words = pluralStringResource(Res.plurals.cooked_times, count, count)
                    val parts = words.split(count.toString(), limit = 2)
                    Text(parts.first(), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (parts.size == 2) {
                        ProvideTextStyle(MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)) { AnimatedCount(shown) }
                        Text(parts[1], style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                StarRating(recipe.myRating, onRate = onRate, size = 32.dp, modifier = Modifier.padding(top = 6.dp))
                Text(stringResource(Res.string.cooked_how_was_it), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(
                    onClick = onClose,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 56.dp),
                ) { Text(stringResource(Res.string.cooked_close), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}
