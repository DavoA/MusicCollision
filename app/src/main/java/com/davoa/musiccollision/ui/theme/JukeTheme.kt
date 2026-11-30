package com.davoa.musiccollision.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.davoa.musiccollision.R

/** 1950s jukebox palette: midnight cabinet, chrome, neon tubes, cream title strips, cherry bakelite. */
object Juke {
    val Night = Color(0xFF0D0919)
    val NightPanel = Color(0xFF181030)
    val NightRaised = Color(0xFF241944)

    val Chrome = Color(0xFFEEF1F6)
    val ChromeMid = Color(0xFFAEB6C4)
    val ChromeDark = Color(0xFF5B6272)

    val NeonRed = Color(0xFFFF3B5C)
    val NeonCyan = Color(0xFF2EF2E0)
    val NeonAmber = Color(0xFFFFB43B)
    val NeonPink = Color(0xFFFF5BD3)

    val Cherry = Color(0xFFC8102E)
    val CherryDark = Color(0xFF6E0A1C)

    val Cream = Color(0xFFFFF3D9)
    val CreamDark = Color(0xFFEBD6AC)
    val Ink = Color(0xFF2A1A2E)
    val InkSoft = Color(0xFF8A7C93)
    val Mist = Color(0xFFCFC6E0)

    val Vinyl = Color(0xFF111014)
    val VinylGroove = Color(0xFF2A2830)

    val NeonCycle = listOf(NeonRed, NeonAmber, NeonCyan, NeonPink)

    fun chrome(vertical: Boolean = true) = if (vertical) {
        Brush.verticalGradient(listOf(Chrome, ChromeMid, ChromeDark, ChromeMid, Chrome))
    } else {
        Brush.horizontalGradient(listOf(ChromeDark, Chrome, ChromeMid, Chrome, ChromeDark))
    }
}

/*
 * Fonts are downloaded at build time (see the workflow):
 *  - Monoton: neon-tube display font for the sign (Latin only)
 *  - Lobster: 50s diner script with Cyrillic — headings
 *  - Russo One: chrome-badge font with Cyrillic — labels, codes, times
 */
val NeonFont = FontFamily(Font(R.font.monoton))
val ScriptFont = FontFamily(Font(R.font.lobster))
val BadgeFont = FontFamily(Font(R.font.russo_one))

private val colors = darkColorScheme(
    primary = Juke.NeonRed,
    onPrimary = Juke.Cream,
    secondary = Juke.NeonCyan,
    onSecondary = Juke.Night,
    tertiary = Juke.NeonAmber,
    background = Juke.Night,
    onBackground = Juke.Cream,
    surface = Juke.NightPanel,
    onSurface = Juke.Cream,
    surfaceVariant = Juke.NightRaised,
    onSurfaceVariant = Juke.Mist,
    outline = Juke.ChromeMid,
    error = Juke.NeonRed,
)

private val typography = Typography(
    displayMedium = TextStyle(fontFamily = ScriptFont, fontSize = 40.sp),
    displaySmall = TextStyle(fontFamily = ScriptFont, fontSize = 32.sp),
    headlineSmall = TextStyle(fontFamily = ScriptFont, fontSize = 26.sp),
    titleLarge = TextStyle(fontFamily = ScriptFont, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = BadgeFont, fontSize = 15.sp),
    titleSmall = TextStyle(fontFamily = BadgeFont, fontSize = 13.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp),
    labelLarge = TextStyle(fontFamily = BadgeFont, fontSize = 15.sp, letterSpacing = 1.sp),
    labelMedium = TextStyle(fontFamily = BadgeFont, fontSize = 12.sp, letterSpacing = 0.5.sp),
    labelSmall = TextStyle(fontFamily = BadgeFont, fontSize = 10.sp, letterSpacing = 1.sp),
)

@Composable
fun JukeTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
