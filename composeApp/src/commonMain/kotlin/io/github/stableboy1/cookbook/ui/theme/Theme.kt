package io.github.stableboy1.cookbook.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.fraunces_600
import io.github.stableboy1.cookbook.resources.fraunces_700
import io.github.stableboy1.cookbook.resources.nunito_400
import io.github.stableboy1.cookbook.resources.nunito_600
import io.github.stableboy1.cookbook.resources.nunito_700
import org.jetbrains.compose.resources.Font

object CookbookColors {
    val Green = Color(0xFF2E5E3E)
    val GreenDark = Color(0xFF1F4229)
    val GreenLight = Color(0xFFD6E6D2)
    val Cream = Color(0xFFF6F0E4)
    val Paper = Color(0xFFFCF8F1)
    val Ink = Color(0xFF1E1C19)
    val InkSoft = Color(0xFF5C564C)

    // "Empty card album slot" placeholder.
    val PlaceholderBackground = Color(0xFF3B3B39)
    val PlaceholderSilhouette = Color(0xFF242423)
    val PlaceholderFrame = Color(0xFF4A4A47)
}

private val LightColors = lightColorScheme(
    primary = CookbookColors.Green,
    onPrimary = Color.White,
    primaryContainer = CookbookColors.GreenLight,
    onPrimaryContainer = Color(0xFF0F2A17),
    secondary = Color(0xFF6B5E4B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE9DFCC),
    onSecondaryContainer = Color(0xFF2A2318),
    tertiary = Color(0xFF8A5A2B),
    onTertiary = Color.White,
    background = CookbookColors.Cream,
    onBackground = CookbookColors.Ink,
    surface = CookbookColors.Cream,
    onSurface = CookbookColors.Ink,
    surfaceVariant = Color(0xFFEDE4D3),
    onSurfaceVariant = CookbookColors.InkSoft,
    surfaceTint = CookbookColors.Green,
    surfaceBright = CookbookColors.Paper,
    surfaceDim = Color(0xFFE3D9C7),
    surfaceContainerLowest = Color(0xFFFFFDF9),
    surfaceContainerLow = CookbookColors.Paper,
    surfaceContainer = Color(0xFFF2EADC),
    surfaceContainerHigh = Color(0xFFEDE4D3),
    surfaceContainerHighest = Color(0xFFE7DDCA),
    outline = Color(0xFFADA290),
    outlineVariant = Color(0xFFDCD2C0),
)

@Composable
private fun cookbookTypography(): Typography {
    val serif = FontFamily(
        Font(Res.font.fraunces_600, FontWeight.SemiBold),
        Font(Res.font.fraunces_700, FontWeight.Bold),
    )
    val sans = FontFamily(
        Font(Res.font.nunito_400, FontWeight.Normal),
        Font(Res.font.nunito_600, FontWeight.SemiBold),
        Font(Res.font.nunito_700, FontWeight.Bold),
    )
    val base = Typography()
    fun TextStyle.serif() = copy(fontFamily = serif, fontWeight = FontWeight.SemiBold)
    fun TextStyle.sans() = copy(fontFamily = sans)
    return Typography(
        displayLarge = base.displayLarge.serif(),
        displayMedium = base.displayMedium.serif(),
        displaySmall = base.displaySmall.serif(),
        headlineLarge = base.headlineLarge.serif(),
        headlineMedium = base.headlineMedium.serif(),
        headlineSmall = base.headlineSmall.serif(),
        titleLarge = base.titleLarge.serif(),
        titleMedium = base.titleMedium.copy(fontFamily = serif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp),
        titleSmall = base.titleSmall.sans().copy(fontWeight = FontWeight.Bold),
        bodyLarge = base.bodyLarge.sans().copy(fontSize = 17.sp, lineHeight = 26.sp),
        bodyMedium = base.bodyMedium.sans().copy(fontSize = 15.sp, lineHeight = 22.sp),
        bodySmall = base.bodySmall.sans(),
        labelLarge = base.labelLarge.sans().copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
        labelMedium = base.labelMedium.sans().copy(fontWeight = FontWeight.SemiBold),
        labelSmall = base.labelSmall.sans().copy(fontWeight = FontWeight.SemiBold),
    )
}

private val CookbookShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Light, warm theme. Dark mode polish is planned for milestone 2. */
@Composable
fun CookbookTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = cookbookTypography(),
        shapes = CookbookShapes,
        content = content,
    )
}
