package com.davoa.musiccollision.ui.modern

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.data.Track
import com.davoa.musiccollision.ui.components.rememberCover
import com.davoa.musiccollision.ui.components.rememberSpinAngle
import com.davoa.musiccollision.ui.theme.Decor
import com.davoa.musiccollision.ui.theme.Modern
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.random.Random

// ===========================================================================
// Background decoration per skin
// ===========================================================================

@Composable
fun SkinDecor(modifier: Modifier = Modifier) {
    when (Modern.skin.decor) {
        Decor.NONE -> Unit
        Decor.GRID -> SynthGrid(modifier)
        Decor.STRIPES -> RetroStripes(modifier)
    }
}

/** Synthwave sun + moving perspective grid (cyberpunk skin). */
@Composable
private fun SynthGrid(modifier: Modifier) {
    val t = rememberInfiniteTransition(label = "grid")
    val move by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "gridMove")
    val pink = Modern.Accent2
    val cyan = Modern.Accent
    Canvas(modifier) {
        val horizon = size.height * 0.78f
        // sun
        val sunC = Offset(size.width / 2, horizon - size.width * 0.05f)
        drawCircle(
            Brush.verticalGradient(listOf(Color(0xFFFFD319).copy(alpha = 0.25f), pink.copy(alpha = 0.25f)), startY = sunC.y - size.width * 0.3f, endY = sunC.y),
            size.width * 0.3f, sunC,
        )
        // horizon glow
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, pink.copy(alpha = 0.18f), Color.Transparent), startY = horizon - 60f, endY = horizon + 60f))
        drawRect(Modern.Bg, Offset(0f, horizon), Size(size.width, size.height - horizon))
        // horizontal lines rushing towards the viewer
        for (i in 0 until 12) {
            val p = ((i + move) / 12f)
            val y = horizon + (size.height - horizon) * p * p
            drawLine(pink.copy(alpha = 0.15f + 0.45f * p), Offset(0f, y), Offset(size.width, y), 1.5f)
        }
        // vertical lines converging to the centre
        for (i in -10..10) {
            drawLine(cyan.copy(alpha = 0.22f), Offset(size.width / 2 + i * size.width * 0.03f, horizon), Offset(size.width / 2 + i * size.width * 0.25f, size.height), 1.2f)
        }
    }
}

/** 80s rainbow stripes in the corner (cassette skin). */
@Composable
private fun RetroStripes(modifier: Modifier) {
    val colors = listOf(Color(0xFFFFC300), Color(0xFFFF8A00), Color(0xFFE63946), Color(0xFF2A9D8F))
    Canvas(modifier) {
        val stripe = 14.dp.toPx()
        rotate(-28f, Offset(size.width, 0f)) {
            colors.forEachIndexed { i, c ->
                drawRect(c.copy(alpha = 0.75f), Offset(size.width * 0.35f, -size.height * 0.04f + i * stripe * 1.25f + size.height * 0.1f), Size(size.width * 1.2f, stripe))
            }
        }
        // faint noise dots like old print
        val rnd = Random(80)
        repeat(160) {
            drawCircle(Modern.Text.copy(alpha = 0.035f), 1.3f, Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height))
        }
    }
}

// ===========================================================================
// Cyberpunk artwork: neon frame, scanlines and an RGB-split glitch now and then
// ===========================================================================

@Composable
fun CyberArt(coverPath: String?, playing: Boolean, modifier: Modifier = Modifier) {
    val cover = rememberCover(coverPath)
    val glitch = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        val rnd = Random(9)
        while (isActive && playing) {
            delay(1800L + rnd.nextLong(2600))
            repeat(3 + rnd.nextInt(4)) {
                glitch.floatValue = (rnd.nextFloat() - 0.5f) * 18f
                delay(50)
            }
            glitch.floatValue = 0f
        }
    }
    val t = rememberInfiniteTransition(label = "cyber")
    val scan by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3000, easing = LinearEasing)), label = "scan")
    val cyan = Modern.Accent
    val pink = Modern.Accent2

    Box(modifier.padding(6.dp)) {
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)).background(Modern.Surface)) {
            if (cover != null) {
                val g = glitch.floatValue
                Image(cover, null, Modifier.fillMaxSize().graphicsLayer { translationX = g }, contentScale = ContentScale.Crop)
                if (g != 0f) {
                    Image(
                        cover, null,
                        Modifier.fillMaxSize().graphicsLayer { translationX = g * 1.8f; alpha = 0.55f },
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.tint(pink, BlendMode.Modulate),
                    )
                    Image(
                        cover, null,
                        Modifier.fillMaxSize().graphicsLayer { translationX = -g * 1.4f; alpha = 0.55f },
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.tint(cyan, BlendMode.Modulate),
                    )
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                // scanlines
                var y = 0f
                while (y < size.height) {
                    drawLine(Color.Black.copy(alpha = 0.18f), Offset(0f, y), Offset(size.width, y), 1.5f)
                    y += 4f
                }
                // moving scan bar
                val sy = size.height * scan
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, cyan.copy(alpha = 0.18f), Color.Transparent), startY = sy - 40f, endY = sy + 40f))
            }
        }
        // neon frame with corner brackets
        Canvas(Modifier.fillMaxSize()) {
            val r = CornerRadius(6.dp.toPx())
            for (i in 3 downTo 1) drawRoundRect(cyan.copy(alpha = 0.12f * (4 - i)), cornerRadius = r, style = Stroke(i * 5.dp.toPx()))
            drawRoundRect(cyan, cornerRadius = r, style = Stroke(2.dp.toPx()))
            val l = size.width * 0.12f
            val s = 4.dp.toPx()
            listOf(
                Offset(0f, 0f) to Offset(1f, 1f), Offset(size.width, 0f) to Offset(-1f, 1f),
                Offset(0f, size.height) to Offset(1f, -1f), Offset(size.width, size.height) to Offset(-1f, -1f),
            ).forEach { (o, d) ->
                drawLine(pink, o, Offset(o.x + l * d.x, o.y), s)
                drawLine(pink, o, Offset(o.x, o.y + l * d.y), s)
            }
        }
    }
}

// ===========================================================================
// 80s cassette: reels spin, tape moves from left to right with progress
// ===========================================================================

@Composable
fun CassetteArt(track: Track?, coverPath: String?, playing: Boolean, progress: Float, modifier: Modifier = Modifier) {
    val spin = rememberSpinAngle(playing, degreesPerSecond = 260f)
    val cover = rememberCover(coverPath)
    val accent = Modern.Accent
    val red = Modern.Accent2
    val text = Modern.Text
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val w = maxWidth
        Box(Modifier.fillMaxWidth().aspectRatio(1.56f)) {
            Canvas(Modifier.fillMaxSize()) { drawCassetteBody(spin.floatValue, progress, accent, red) }
            // label with title (drawn text)
            Canvas(Modifier.fillMaxSize()) {
                val paint = android.graphics.Paint().apply {
                    isAntiAlias = true
                    color = android.graphics.Color.rgb(40, 30, 25)
                    textSize = size.height * 0.075f
                    typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
                }
                val title = (track?.title ?: "MIX TAPE").uppercase()
                val artist = track?.performer.orEmpty()
                drawContext.canvas.nativeCanvas.drawText(ellipsize(title, paint, size.width * 0.62f), size.width * 0.27f, size.height * 0.2f, paint)
                paint.textSize = size.height * 0.058f
                paint.typeface = android.graphics.Typeface.MONOSPACE
                paint.color = android.graphics.Color.rgb(110, 90, 70)
                drawContext.canvas.nativeCanvas.drawText(ellipsize(artist, paint, size.width * 0.62f), size.width * 0.27f, size.height * 0.28f, paint)
                paint.textSize = size.height * 0.11f
                paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
                paint.color = android.graphics.Color.argb(255, (red.red * 255).toInt(), (red.green * 255).toInt(), (red.blue * 255).toInt())
                drawContext.canvas.nativeCanvas.drawText("A", size.width * 0.105f, size.height * 0.27f, paint)
            }
            // small cover sticker on the label
            if (cover != null) {
                Image(
                    cover, null,
                    Modifier
                        .offset(x = w * 0.84f, y = w * 0.06f)
                        .size(w * 0.09f)
                        .clip(RoundedCornerShape(3.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

private fun ellipsize(s: String, paint: android.graphics.Paint, max: Float): String {
    if (paint.measureText(s) <= max) return s
    var t = s
    while (t.isNotEmpty() && paint.measureText("$t…") > max) t = t.dropLast(1)
    return "$t…"
}

private fun DrawScope.drawCassetteBody(angle: Float, progress: Float, accent: Color, red: Color) {
    val w = size.width
    val h = size.height
    val shell = CornerRadius(w * 0.04f)
    // shadow + shell
    drawRoundRect(Color.Black.copy(alpha = 0.45f), Offset(6f, 10f), size, shell)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF3A3330), Color(0xFF1E1A18))), cornerRadius = shell)
    drawRoundRect(Color.White.copy(alpha = 0.08f), cornerRadius = shell, style = Stroke(2f))
    // label
    val labelTop = h * 0.07f
    val label = Size(w * 0.9f, h * 0.55f)
    val labelLeft = w * 0.05f
    drawRoundRect(Color(0xFFF4E9D8), Offset(labelLeft, labelTop), label, CornerRadius(w * 0.02f))
    // 80s stripes on label
    listOf(Color(0xFFFFC300), Color(0xFFFF8A00), red, Color(0xFF2A9D8F)).forEachIndexed { i, c ->
        drawRect(c, Offset(labelLeft, labelTop + label.height * (0.36f + i * 0.055f)), Size(label.width, label.height * 0.045f))
    }
    // window
    val win = Size(w * 0.56f, h * 0.24f)
    val winOff = Offset((w - win.width) / 2, h * 0.3f)
    drawRoundRect(Color(0xFF15110F), winOff, win, CornerRadius(win.height / 2))
    drawRoundRect(Color.White.copy(alpha = 0.06f), winOff, win, CornerRadius(win.height / 2), style = Stroke(2f))
    // tape on reels
    val left = Offset(w * 0.33f, winOff.y + win.height / 2)
    val right = Offset(w * 0.67f, winOff.y + win.height / 2)
    val hub = h * 0.07f
    val maxTape = h * 0.16f
    val p = progress.coerceIn(0f, 1f)
    val leftR = hub + (maxTape - hub) * (1f - p)
    val rightR = hub + (maxTape - hub) * p
    drawCircle(Color(0xFF3B2A20), leftR, left)
    drawCircle(Color(0xFF3B2A20), rightR, right)
    // hubs with spokes
    listOf(left, right).forEach { c ->
        drawCircle(Color(0xFFEDE6DA), hub, c)
        rotate(angle, c) {
            for (i in 0 until 6) {
                rotate(i * 60f, c) {
                    drawRect(Color(0xFF8A7764), Offset(c.x - hub * 0.12f, c.y - hub * 0.95f), Size(hub * 0.24f, hub * 0.35f))
                }
            }
        }
        drawCircle(Color(0xFF15110F), hub * 0.45f, c)
    }
    // bottom trapezoid with screw holes
    val trapTop = h * 0.74f
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(w * 0.2f, trapTop)
        lineTo(w * 0.8f, trapTop)
        lineTo(w * 0.86f, h)
        lineTo(w * 0.14f, h)
        close()
    }
    drawPath(path, Color(0xFF2A2421))
    listOf(0.32f, 0.44f, 0.56f, 0.68f).forEach { x -> drawCircle(Color(0xFF0E0C0B), h * 0.025f, Offset(w * x, h * 0.9f)) }
    listOf(Offset(w * 0.05f, h * 0.06f), Offset(w * 0.95f, h * 0.06f), Offset(w * 0.05f, h * 0.94f), Offset(w * 0.95f, h * 0.94f)).forEach {
        drawCircle(Color(0xFF8A8A8A), h * 0.022f, it)
        drawLine(Color(0xFF444444), it - Offset(h * 0.014f, 0f), it + Offset(h * 0.014f, 0f), 2f)
    }
    // glowing "play" LED
    drawCircle(lerp(accent, Color.White, 0.2f), h * 0.018f, Offset(w * 0.9f, h * 0.8f))
}
