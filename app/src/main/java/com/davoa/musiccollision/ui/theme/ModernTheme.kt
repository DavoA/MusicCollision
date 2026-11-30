package com.davoa.musiccollision.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.davoa.musiccollision.R

/** How the big artwork in the player is shown. */
enum class ArtStyle { COVER, CASSETTE, CYBER }

/** Background decoration. */
enum class Decor { NONE, GRID, STRIPES }

/** One skin of the streaming-style layout. */
data class Skin(
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val divider: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val accent: Color,
    val accentDark: Color,
    val accent2: Color,
    val onAccent: Color,
    val isLight: Boolean,
    val display: FontFamily,
    val art: ArtStyle,
    val decor: Decor,
)

object Skins {
    val Modern = Skin(
        bg = Color(0xFF121212), surface = Color(0xFF1E1E1E), surfaceHigh = Color(0xFF2A2A2A), divider = Color(0xFF2E2E2E),
        text = Color.White, textDim = Color(0xFFB3B3B3), textFaint = Color(0xFF7A7A7A),
        accent = Color(0xFF1ED760), accentDark = Color(0xFF169C46), accent2 = Color(0xFF7B61FF), onAccent = Color.Black,
        isLight = false, display = FontFamily.SansSerif, art = ArtStyle.COVER, decor = Decor.NONE,
    )
    val Cyber = Skin(
        bg = Color(0xFF0A0614), surface = Color(0xFF140C26), surfaceHigh = Color(0xFF1E1238), divider = Color(0xFF2B1A4D),
        text = Color(0xFFE9F7FF), textDim = Color(0xFF9FB3D1), textFaint = Color(0xFF5E6A8A),
        accent = Color(0xFF00F0FF), accentDark = Color(0xFF00A8B5), accent2 = Color(0xFFFF2A6D), onAccent = Color(0xFF0A0614),
        isLight = false, display = FontFamily(Font(R.font.russo_one)), art = ArtStyle.CYBER, decor = Decor.GRID,
    )
    val Cassette = Skin(
        bg = Color(0xFF1F1A17), surface = Color(0xFF2B2420), surfaceHigh = Color(0xFF3A302A), divider = Color(0xFF4A3D33),
        text = Color(0xFFF4E9D8), textDim = Color(0xFFC9B49A), textFaint = Color(0xFF8A7764),
        accent = Color(0xFFFF8A00), accentDark = Color(0xFFC96A00), accent2 = Color(0xFFE63946), onAccent = Color(0xFF1F1A17),
        isLight = false, display = FontFamily(Font(R.font.rubik_mono_one)), art = ArtStyle.CASSETTE, decor = Decor.STRIPES,
    )
    val Light = Skin(
        bg = Color(0xFFF6F6F9), surface = Color.White, surfaceHigh = Color(0xFFECECF2), divider = Color(0xFFE0E0E8),
        text = Color(0xFF111114), textDim = Color(0xFF5B5B66), textFaint = Color(0xFF9A9AA5),
        accent = Color(0xFF6C4DFF), accentDark = Color(0xFF4E33D6), accent2 = Color(0xFFFF6B9A), onAccent = Color.White,
        isLight = true, display = FontFamily.SansSerif, art = ArtStyle.COVER, decor = Decor.NONE,
    )
}

/** Current skin colours; reads are tracked by Compose, so switching recolours everything. */
object Modern {
    var skin by mutableStateOf(Skins.Modern)

    val Bg get() = skin.bg
    val Surface get() = skin.surface
    val SurfaceHigh get() = skin.surfaceHigh
    val Divider get() = skin.divider
    val Text get() = skin.text
    val TextDim get() = skin.textDim
    val TextFaint get() = skin.textFaint
    val Accent get() = skin.accent
    val AccentDark get() = skin.accentDark
    val Accent2 get() = skin.accent2
    val OnAccent get() = skin.onAccent
}

@Composable
fun ModernTheme(content: @Composable () -> Unit) {
    val s = Modern.skin
    val colors = if (s.isLight) {
        lightColorScheme(
            primary = s.accent, onPrimary = s.onAccent, secondary = s.accent, background = s.bg, onBackground = s.text,
            surface = s.surface, onSurface = s.text, surfaceVariant = s.surfaceHigh, onSurfaceVariant = s.textDim, outline = s.divider,
        )
    } else {
        darkColorScheme(
            primary = s.accent, onPrimary = s.onAccent, secondary = s.accent, background = s.bg, onBackground = s.text,
            surface = s.surface, onSurface = s.text, surfaceVariant = s.surfaceHigh, onSurfaceVariant = s.textDim, outline = s.divider,
        )
    }
    val sans = FontFamily.SansSerif
    val display = s.display
    val big = if (display == FontFamily.SansSerif) FontWeight.Black else FontWeight.Normal
    val typography = Typography(
        displaySmall = TextStyle(fontFamily = display, fontWeight = big, fontSize = 30.sp, letterSpacing = (-0.5).sp),
        headlineMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 26.sp),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = if (display == FontFamily.SansSerif) FontWeight.Bold else FontWeight.Normal,
            fontSize = if (display == FontFamily.SansSerif) 21.sp else 17.sp,
            lineHeight = if (display == FontFamily.SansSerif) 26.sp else 22.sp,
        ),
        titleLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 18.sp),
        titleMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
        titleSmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
        bodyLarge = TextStyle(fontFamily = sans, fontSize = 16.sp),
        bodyMedium = TextStyle(fontFamily = sans, fontSize = 14.sp),
        bodySmall = TextStyle(fontFamily = sans, fontSize = 12.sp),
        labelLarge = TextStyle(fontFamily = sans, fontWeight = FontWeight.Bold, fontSize = 15.sp),
        labelMedium = TextStyle(fontFamily = sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
        labelSmall = TextStyle(fontFamily = sans, fontWeight = FontWeight.Medium, fontSize = 11.sp),
    )
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
