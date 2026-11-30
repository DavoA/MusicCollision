package com.davoa.musiccollision.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.davoa.musiccollision.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Retro western saloon palette: dark wood, brass, whiskey, parchment and vinyl black. */
object Saloon {
    val WoodDarkest = Color(0xFF1A0F08)
    val WoodDark = Color(0xFF24160D)
    val Wood = Color(0xFF3A2416)
    val WoodLight = Color(0xFF5A3A22)
    val Brass = Color(0xFFD4A24C)
    val BrassDim = Color(0xFF9C7634)
    val Whiskey = Color(0xFFB8692A)
    val Burgundy = Color(0xFF8B2E2E)
    val Parchment = Color(0xFFEAD7B0)
    val ParchmentDark = Color(0xFFD9BF8C)
    val Ink = Color(0xFF2B1A0E)
    val InkSoft = Color(0xFF6B4E33)
    val Cream = Color(0xFFF3E2C3)
    val Vinyl = Color(0xFF121010)
    val VinylGroove = Color(0xFF2C2727)
}

private val colors = darkColorScheme(
    primary = Saloon.Brass,
    onPrimary = Saloon.Ink,
    secondary = Saloon.Whiskey,
    onSecondary = Saloon.Cream,
    tertiary = Saloon.Burgundy,
    background = Saloon.WoodDark,
    onBackground = Saloon.Cream,
    surface = Saloon.Wood,
    onSurface = Saloon.Cream,
    surfaceVariant = Saloon.WoodLight,
    onSurfaceVariant = Saloon.ParchmentDark,
    outline = Saloon.BrassDim,
    error = Color(0xFFE06A5A),
)

/*
 * Fonts are downloaded at build time (see the workflow):
 *  - Rye: western poster font for the brand / Latin decorations (no Cyrillic)
 *  - Kelly Slab: slab-serif "saloon sign" font that supports Cyrillic — Russian headings
 *  - Special Elite: worn typewriter font for numbers and times
 */
val BrandFont = FontFamily(Font(R.font.rye_regular))
val WesternFont = FontFamily(Font(R.font.kelly_slab))
val TypewriterFont = FontFamily(Font(R.font.special_elite))
private val Serif = FontFamily.Serif

private val typography = Typography(
    displayMedium = TextStyle(fontFamily = WesternFont, fontSize = 34.sp, letterSpacing = 2.sp),
    displaySmall = TextStyle(fontFamily = WesternFont, fontSize = 28.sp, letterSpacing = 2.sp),
    headlineSmall = TextStyle(fontFamily = WesternFont, fontSize = 22.sp, letterSpacing = 1.5.sp),
    titleLarge = TextStyle(fontFamily = WesternFont, fontSize = 20.sp, letterSpacing = 1.sp),
    titleMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 16.sp),
    titleSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    bodyLarge = TextStyle(fontFamily = Serif, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = Serif, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = Serif, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = WesternFont, fontSize = 15.sp, letterSpacing = 1.5.sp),
    labelMedium = TextStyle(fontFamily = WesternFont, fontSize = 13.sp, letterSpacing = 0.5.sp),
    labelSmall = TextStyle(fontFamily = WesternFont, fontSize = 11.sp, letterSpacing = 0.5.sp),
)

@Composable
fun SaloonTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
