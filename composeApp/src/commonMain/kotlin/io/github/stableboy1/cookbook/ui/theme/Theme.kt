package io.github.stableboy1.cookbook.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.stableboy1.cookbook.platform.themeBackgroundHook
import io.github.stableboy1.cookbook.resources.Res
import io.github.stableboy1.cookbook.resources.nunito_400
import io.github.stableboy1.cookbook.resources.nunito_600
import io.github.stableboy1.cookbook.resources.nunito_700
import io.github.stableboy1.cookbook.resources.nunito_800
import org.jetbrains.compose.resources.Font

object CookbookColors {
    /** Sage: buttons, selected chips, timer bars. */
    val Green = Color(0xFF6B8A66)
    /** Darker sage for green text and icons, so they stay readable on butter yellow. */
    val GreenText = Color(0xFF4E6E4B)
    val GreenDark = Color(0xFF3E5A3B)
    val GreenLight = Color(0xFFDDE8D6)
    /** Light butter yellow background. */
    val Cream = Color(0xFFFEF8E2)
    val Paper = Color(0xFFFFFDF3)
    val Ink = Color(0xFF1E1C19)
    val InkSoft = Color(0xFF5C564C)

    // "Empty card album slot" placeholder: soft butter in light mode, dark grey in dark mode.
    val PlaceholderLight = PlaceholderColors(Color(0xFFF6ECC8), Color(0xFFDCCB92), Color(0xFFEADDAF))
    val PlaceholderDark = PlaceholderColors(Color(0xFF3B3B39), Color(0xFF242423), Color(0xFF4A4A47))
}

/** The picture for recipes without a photo. */
data class PlaceholderColors(val background: Color, val silhouette: Color, val frame: Color)

private val LightColors = lightColorScheme(
    primary = CookbookColors.Green,
    onPrimary = Color.White,
    primaryContainer = CookbookColors.GreenLight,
    onPrimaryContainer = Color(0xFF22351F),
    secondary = Color(0xFF6B5E4B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0E5BE),
    onSecondaryContainer = Color(0xFF2A2318),
    tertiary = Color(0xFF8A5A2B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF7DFC3),
    onTertiaryContainer = Color(0xFF3F2710),
    background = CookbookColors.Cream,
    onBackground = CookbookColors.Ink,
    surface = CookbookColors.Cream,
    onSurface = CookbookColors.Ink,
    surfaceVariant = Color(0xFFF3E9C4),
    onSurfaceVariant = CookbookColors.InkSoft,
    surfaceTint = CookbookColors.Green,
    surfaceBright = CookbookColors.Paper,
    surfaceDim = Color(0xFFEBDFB2),
    surfaceContainerLowest = Color(0xFFFFFEF8),
    surfaceContainerLow = CookbookColors.Paper,
    surfaceContainer = Color(0xFFF8EFCF),
    surfaceContainerHigh = Color(0xFFF3E9C4),
    surfaceContainerHighest = Color(0xFFEDE2B8),
    outline = Color(0xFFB0A57E),
    outlineVariant = Color(0xFFE6DAB0),
    inverseSurface = Color(0xFF2F2C27),
    inverseOnSurface = CookbookColors.Cream,
    inversePrimary = Color(0xFFB9D3B2),
)

/** Dark mode: warm charcoal instead of black, cream text, the same green a little brighter. */
private val DarkColors = darkColorScheme(
    // Bright enough for green text buttons on charcoal, dark enough for cream text on filled buttons.
    primary = Color(0xFF64835F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF33402F),
    onPrimaryContainer = Color(0xFFCFE0C8),
    secondary = Color(0xFFCFC2AC),
    onSecondary = Color(0xFF2A2318),
    secondaryContainer = Color(0xFF3A342A),
    onSecondaryContainer = Color(0xFFEDE3D0),
    tertiary = Color(0xFFE0B183),
    onTertiary = Color(0xFF3A2410),
    tertiaryContainer = Color(0xFF4A3620),
    onTertiaryContainer = Color(0xFFF3DCC0),
    background = Color(0xFF1B1A17),
    onBackground = Color(0xFFEEE7DA),
    surface = Color(0xFF1B1A17),
    onSurface = Color(0xFFEEE7DA),
    surfaceVariant = Color(0xFF34312B),
    onSurfaceVariant = Color(0xFFADA494),
    surfaceTint = Color(0xFF64835F),
    surfaceBright = Color(0xFF3A3731),
    surfaceDim = Color(0xFF1B1A17),
    surfaceContainerLowest = Color(0xFF262420),
    surfaceContainerLow = Color(0xFF22201C),
    surfaceContainer = Color(0xFF2A2824),
    surfaceContainerHigh = Color(0xFF34312B),
    surfaceContainerHighest = Color(0xFF3E3A33),
    outline = Color(0xFF7A7264),
    outlineVariant = Color(0xFF3F3B34),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    inverseSurface = Color(0xFFEEE7DA),
    inverseOnSurface = Color(0xFF1B1A17),
    inversePrimary = CookbookColors.Green,
)

/** Green for headings and icons: darker sage on butter yellow, soft sage on charcoal. */
val LocalAccent = staticCompositionLocalOf { CookbookColors.GreenText }

val LocalPlaceholder = staticCompositionLocalOf { CookbookColors.PlaceholderLight }

@Composable
private fun cookbookTypography(): Typography {
    val sans = FontFamily(
        Font(Res.font.nunito_400, FontWeight.Normal),
        Font(Res.font.nunito_600, FontWeight.SemiBold),
        Font(Res.font.nunito_700, FontWeight.Bold),
        Font(Res.font.nunito_800, FontWeight.ExtraBold),
    )
    val base = Typography()
    // Titles and headings: Nunito Sans ExtraBold (same family as the tags).
    fun TextStyle.heading() = copy(fontFamily = sans, fontWeight = FontWeight.ExtraBold)
    fun TextStyle.sans() = copy(fontFamily = sans)
    return Typography(
        displayLarge = base.displayLarge.heading(),
        displayMedium = base.displayMedium.heading(),
        displaySmall = base.displaySmall.heading(),
        headlineLarge = base.headlineLarge.heading(),
        headlineMedium = base.headlineMedium.heading(),
        headlineSmall = base.headlineSmall.heading(),
        titleLarge = base.titleLarge.heading(),
        titleMedium = base.titleMedium.heading().copy(fontSize = 17.sp),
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

/** Warm theme; light unless dark mode is switched on in the menu. */
@Composable
fun CookbookTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalAccent provides if (darkTheme) Color(0xFFADC7A6) else CookbookColors.GreenText,
        LocalPlaceholder provides if (darkTheme) CookbookColors.PlaceholderDark else CookbookColors.PlaceholderLight,
    ) {
        val scheme = if (darkTheme) DarkColors else LightColors
        themeBackgroundHook?.let { hook ->
            val argb = scheme.background.toArgb()
            LaunchedEffect(argb) { hook(argb) }
        }
        MaterialTheme(
            colorScheme = scheme,
            typography = cookbookTypography(),
            shapes = CookbookShapes,
            content = content,
        )
    }
}
