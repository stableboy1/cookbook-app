package io.github.stableboy1.cookbook.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The few line icons Material doesn't have, drawn with the same line as its outlined ones. */
object KitchenIcons {
    /** Difficulty: one hat for easy, three for hard. */
    val ChefHat: ImageVector by lazy {
        line("ChefHat", "M7 14.5a4 4 0 0 1-.7-7.9 5.9 5.9 0 0 1 11.4 0 4 4 0 0 1-.7 7.9V20H7z", "M7 16.8h10")
    }

    /** Servings: a plate between a fork and a knife. */
    val Plate: ImageVector by lazy {
        line(
            "Plate",
            "M7 12.5a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0 -11 0z",
            "M10.2 12.5a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0 -4.6 0z",
            "M1.8 4.5v3.2a1.5 1.5 0 0 0 3 0V4.5M3.3 9.3V20",
            "M22 20V4.5c-1.3.9-1.7 3.7-1.5 7.5h1.5",
        )
    }

    /** Spin the wheel. */
    val Wheel: ImageVector by lazy {
        line(
            "Wheel",
            "M4 13.2a8 8 0 1 0 16 0a8 8 0 1 0 -16 0z",
            "M12 5.2v16M4 13.2h16M6.4 7.5l11.2 11.4M17.6 7.5L6.4 18.9",
            "M10 2h4l-2 3.2z",
        )
    }

    private fun line(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach {
                addPath(
                    addPathNodes(it),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.8f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}

/** One, two or three chef's hats; the word next to it says the same. */
@Composable
fun DifficultyHats(level: Int, tint: Color = LocalContentColor.current, size: Dp = 18.dp) {
    Row { repeat(level) { Icon(KitchenIcons.ChefHat, contentDescription = null, tint = tint, modifier = Modifier.size(size)) } }
}
