package com.davoa.musiccollision.ui.modern

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
// 80s cassette
// ===========================================================================

/** Colours of one cassette, taken from the track's cover. */
data class CassetteColors(val stripes: List<Color>, val shell: Color, val shellDark: Color, val bottom: Color)

private val DefaultCassette = CassetteColors(
    stripes = listOf(Color(0xFFFFC300), Color(0xFFFF8A00), Color(0xFFE63946), Color(0xFF2A9D8F)),
    shell = Color(0xFF3A3330),
    shellDark = Color(0xFF1E1A18),
    bottom = Color(0xFF2A2421),
)

/** Stripes and the plastic shell both follow the cover (classic 80s colours when there is no cover). */
@Composable
fun rememberCassetteColors(coverPath: String?): CassetteColors {
    val cover = rememberCover(coverPath)
    val colors by produceState(DefaultCassette, cover) {
        value = cover?.let { bmp ->
            withContext(Dispatchers.Default) {
                runCatching {
                    val p = androidx.palette.graphics.Palette.from(bmp.asAndroidBitmap()).maximumColorCount(20).generate()
                    val picks = listOfNotNull(
                        p.lightVibrantSwatch, p.vibrantSwatch, p.darkVibrantSwatch, p.lightMutedSwatch, p.mutedSwatch, p.dominantSwatch,
                    ).map { Color(it.rgb) }.distinct()
                    if (picks.size < 2) return@runCatching null
                    // shell: the cover's main colour, a bit darker so the cream label stands out (like coloured 80s plastic)
                    val base = Color((p.dominantSwatch ?: p.vibrantSwatch ?: p.mutedSwatch)!!.rgb)
                    val shell = lerp(base, Color.Black, 0.28f)
                    CassetteColors(
                        stripes = (picks + picks).take(4),
                        shell = shell,
                        shellDark = lerp(base, Color.Black, 0.6f),
                        bottom = lerp(base, Color.Black, 0.45f),
                    )
                }.getOrNull()
            }
        } ?: DefaultCassette
    }
    val shell by androidx.compose.animation.animateColorAsState(colors.shell, tween(500), label = "shell")
    val shellDark by androidx.compose.animation.animateColorAsState(colors.shellDark, tween(500), label = "shellDark")
    val bottom by androidx.compose.animation.animateColorAsState(colors.bottom, tween(500), label = "bottom")
    return colors.copy(shell = shell, shellDark = shellDark, bottom = bottom)
}

/** Just the cassette (used where there's no deck). */
@Composable
fun CassetteArt(track: Track?, coverPath: String?, playing: Boolean, progress: Float, modifier: Modifier = Modifier) {
    val spin = rememberSpinAngle(playing, degreesPerSecond = 260f)
    val colors = rememberCassetteColors(coverPath)
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        Cassette(track, coverPath, spin.floatValue, progress, colors, Modifier.fillMaxWidth().aspectRatio(1.56f))
    }
}

@Composable
private fun Cassette(track: Track?, coverPath: String?, angle: Float, progress: Float, colors: CassetteColors, modifier: Modifier, side: Char = 'A') {
    val cover = rememberCover(coverPath)
    BoxWithConstraints(modifier) {
        val w = maxWidth
        Canvas(Modifier.fillMaxSize()) { drawCassetteBody(angle, progress, colors) }
        Canvas(Modifier.fillMaxSize()) {
            val paint = android.graphics.Paint().apply {
                isAntiAlias = true
                color = android.graphics.Color.rgb(40, 30, 25)
                textSize = size.height * 0.075f
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
            }
            val title = (track?.title ?: "MIX TAPE").uppercase()
            val artist = track?.performer.orEmpty()
            drawContext.canvas.nativeCanvas.drawText(ellipsize(title, paint, size.width * 0.58f), size.width * 0.2f, size.height * 0.165f, paint)
            paint.textSize = size.height * 0.058f
            paint.typeface = android.graphics.Typeface.MONOSPACE
            paint.color = android.graphics.Color.rgb(110, 90, 70)
            drawContext.canvas.nativeCanvas.drawText(ellipsize(artist, paint, size.width * 0.58f), size.width * 0.2f, size.height * 0.245f, paint)
            paint.textSize = size.height * 0.11f
            paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
            val a = colors.stripes[2]
            paint.color = android.graphics.Color.rgb((a.red * 255).toInt(), (a.green * 255).toInt(), (a.blue * 255).toInt())
            drawContext.canvas.nativeCanvas.drawText(side.toString(), size.width * 0.09f, size.height * 0.235f, paint)
        }
        if (cover != null) {
            Image(
                cover, null,
                Modifier.offset(x = w * 0.84f, y = w * 0.06f).size(w * 0.09f).clip(RoundedCornerShape(3.dp)),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

private fun ellipsize(s: String, paint: android.graphics.Paint, max: Float): String {
    if (paint.measureText(s) <= max) return s
    var t = s
    while (t.isNotEmpty() && paint.measureText("$t…") > max) t = t.dropLast(1)
    return "$t…"
}

private fun DrawScope.drawCassetteBody(angle: Float, progress: Float, colors: CassetteColors) {
    val w = size.width
    val h = size.height
    val shell = CornerRadius(w * 0.04f)
    drawRoundRect(Color.Black.copy(alpha = 0.45f), Offset(6f, 10f), size, shell)
    drawRoundRect(Brush.verticalGradient(listOf(colors.shell, colors.shellDark)), cornerRadius = shell)
    drawRoundRect(Color.White.copy(alpha = 0.08f), cornerRadius = shell, style = Stroke(2f))
    val labelTop = h * 0.07f
    val label = Size(w * 0.9f, h * 0.55f)
    val labelLeft = w * 0.05f
    drawRoundRect(Color(0xFFF4E9D8), Offset(labelLeft, labelTop), label, CornerRadius(w * 0.02f))
    colors.stripes.take(4).forEachIndexed { i, c ->
        drawRect(c, Offset(labelLeft, h * (0.285f + i * 0.016f)), Size(label.width, h * 0.012f))
    }
    val win = Size(w * 0.56f, h * 0.22f)
    val winOff = Offset((w - win.width) / 2, h * 0.37f)
    drawRoundRect(Color(0xFF15110F), winOff, win, CornerRadius(win.height / 2))
    drawRoundRect(Color.White.copy(alpha = 0.06f), winOff, win, CornerRadius(win.height / 2), style = Stroke(2f))
    val left = Offset(w * 0.33f, winOff.y + win.height / 2)
    val right = Offset(w * 0.67f, winOff.y + win.height / 2)
    val hub = h * 0.07f
    val maxTape = h * 0.145f
    val p = progress.coerceIn(0f, 1f)
    val leftR = hub + (maxTape - hub) * (1f - p)
    val rightR = hub + (maxTape - hub) * p
    drawCircle(Color(0xFF3B2A20), leftR, left)
    drawCircle(Color(0xFF3B2A20), rightR, right)
    // tape running between the reels
    drawLine(Color(0xFF3B2A20), Offset(left.x, left.y + leftR), Offset(right.x, right.y + rightR), 2f)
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
    val trapTop = h * 0.74f
    val path = androidx.compose.ui.graphics.Path().apply {
        moveTo(w * 0.2f, trapTop); lineTo(w * 0.8f, trapTop); lineTo(w * 0.86f, h); lineTo(w * 0.14f, h); close()
    }
    drawPath(path, colors.bottom)
    listOf(0.32f, 0.44f, 0.56f, 0.68f).forEach { x -> drawCircle(Color(0xFF0E0C0B), h * 0.025f, Offset(w * x, h * 0.9f)) }
    listOf(Offset(w * 0.05f, h * 0.06f), Offset(w * 0.95f, h * 0.06f), Offset(w * 0.05f, h * 0.94f), Offset(w * 0.95f, h * 0.94f)).forEach {
        drawCircle(Color(0xFF8A8A8A), h * 0.022f, it)
        drawLine(Color(0xFF444444), it - Offset(h * 0.014f, 0f), it + Offset(h * 0.014f, 0f), 2f)
    }
}

// ===========================================================================
// Cassette deck: the tape plays inside a deck; changing songs = a hand swaps the cassette
// ===========================================================================

private fun seg(p: Float, from: Float, to: Float) = ((p - from) / (to - from)).coerceIn(0f, 1f)
private fun ease(t: Float) = t * t * (3 - 2 * t)

@Composable
fun CassetteDeck(
    track: Track?,
    coverPath: String?,
    playing: Boolean,
    progress: Float,
    positionMs: Long,
    spectrum: FloatArray?,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
    onPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
    side: Char = 'A',
    onFlip: () -> Unit = {},
) {
    // The cassette currently in the deck and its cover (changes mid-animation)
    var shown by remember { mutableStateOf(track) }
    var shownCover by remember { mutableStateOf(coverPath) }
    var shownSide by remember { mutableStateOf(side) }
    var flipping by remember { mutableStateOf(false) }
    val swap = remember { Animatable(1f) }
    LaunchedEffect(track?.key, side) {
        val sideChanged = side != shownSide
        if (!sideChanged && (shown == null || shown?.key == track?.key)) {
            shown = track
            shownCover = coverPath
            return@LaunchedEffect
        }
        flipping = sideChanged
        swap.snapTo(0f)
        com.davoa.musiccollision.player.Sfx.play(com.davoa.musiccollision.player.Sfx.Kind.KEY)
        swap.animateTo(0.25f, tween(375, easing = LinearEasing))
        com.davoa.musiccollision.player.Sfx.play(com.davoa.musiccollision.player.Sfx.Kind.CLACK)
        swap.animateTo(0.5f, tween(375, easing = LinearEasing))
        if (sideChanged) com.davoa.musiccollision.player.Sfx.play(com.davoa.musiccollision.player.Sfx.Kind.FLIP)
        shown = track
        shownCover = coverPath
        shownSide = side
        swap.animateTo(0.75f, tween(400, easing = LinearEasing))
        com.davoa.musiccollision.player.Sfx.play(com.davoa.musiccollision.player.Sfx.Kind.CLACK)
        swap.animateTo(1f, tween(450, easing = LinearEasing))
        flipping = false
    }
    LaunchedEffect(coverPath) { if (shown?.key == track?.key) shownCover = coverPath }

    val p = swap.value
    val swapping = p < 1f
    val spin = rememberSpinAngle(playing && !swapping, degreesPerSecond = 260f)
    val colors = rememberCassetteColors(shownCover)
    val fake by com.davoa.musiccollision.ui.components.rememberFakeLevel(playing && !swapping, seed = 5)

    // timeline
    val doorOpen = if (p < 0.5f) ease(seg(p, 0f, 0.12f)) else 1f - ease(seg(p, 0.88f, 1f))
    val lift = if (p < 0.5f) ease(seg(p, 0.27f, 0.5f)) else 1f - ease(seg(p, 0.5f, 0.73f))
    val handDown = when {
        p < 0.5f -> ease(seg(p, 0.06f, 0.22f))
        else -> 1f - ease(seg(p, 0.78f, 0.92f))
    }
    val grip = if (p < 0.5f) ease(seg(p, 0.22f, 0.27f)) else 1f - ease(seg(p, 0.73f, 0.78f))
    val dragX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(0.92f)) {
        val side = maxWidth
        val sidePx = constraints.maxWidth.toFloat()
        val bayTop = maxHeight * 0.12f
        val bayH = maxHeight * 0.55f
        val casW = side * 0.8f
        val casH = casW / 1.56f
        val casX = (side - casW) / 2
        val casY = bayTop + (bayH - casH) / 2
        val travel = with(androidx.compose.ui.platform.LocalDensity.current) { (casY + casH + 40.dp).toPx() }

        // deck body, counter, VU meters
        Canvas(Modifier.fillMaxSize()) {
            drawDeckBody(bayTop.toPx(), bayH.toPx())
            drawCounter(positionMs)
            val lv = spectrum
            val l = if (lv != null && lv.isNotEmpty()) lv.take(lv.size / 2).average().toFloat() * 1.6f else fake
            val r = if (lv != null && lv.isNotEmpty()) lv.drop(lv.size / 2).average().toFloat() * 2.2f else fake * 0.92f
            drawVu(size.height * 0.705f, l.coerceIn(0f, 1f), "L")
            drawVu(size.height * 0.745f, r.coerceIn(0f, 1f), "R")
        }
        // the cassette (lifted out / in by the hand), swipe to change
        Box(
            Modifier
                .offset(x = casX, y = casY)
                .size(casW, casH)
                .graphicsLayer {
                    translationY = -lift * travel
                    translationX = dragX.value
                    rotationZ = dragX.value / sidePx * 6f - lift * 3f
                    if (flipping) {
                        val f = seg(p, 0.35f, 0.65f)
                        rotationY = if (f < 0.5f) f * 180f else (f - 1f) * 180f
                        cameraDistance = 16f * density
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            val v = dragX.value
                            // switch right away: the hand does the "taking out", the cassette just settles back
                            if (v < -sidePx * 0.08f) onNext() else if (v > sidePx * 0.08f) onPrevious()
                            scope.launch { dragX.animateTo(0f, tween(220)) }
                        },
                        onDragCancel = { scope.launch { dragX.animateTo(0f) } },
                    ) { ch, d ->
                        ch.consume()
                        if (!swapping) scope.launch { dragX.snapTo((dragX.value + d * 0.5f).coerceIn(-sidePx * 0.12f, sidePx * 0.12f)) }
                    }
                }
                .pointerInput(Unit) { detectTapGestures(onTap = { onToggle() }) },
        ) {
            Cassette(shown, shownCover, spin.floatValue, progress, colors, Modifier.fillMaxSize(), shownSide)
        }
        // smoked-glass door (tilts open towards you)
        Canvas(
            Modifier
                .offset(x = side * 0.06f, y = bayTop)
                .size(side * 0.88f, bayH)
                .graphicsLayer {
                    rotationX = -doorOpen * 70f
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                    cameraDistance = 14f * density
                    alpha = 1f - doorOpen * 0.35f
                },
        ) { drawDoor() }
        // the hand
        if (handDown > 0f) {
            Canvas(Modifier.fillMaxSize()) {
                val gripX = (casX + casW / 2).toPx()
                val gripY = casY.toPx() - lift * travel
                // hand comes from above the screen down to the cassette's top edge
                val y = gripY - (1f - handDown) * (gripY + size.height * 0.5f)
                drawHand(Offset(gripX, y), casW.toPx(), grip)
            }
        }
        // transport keys
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight * 0.17f)
                .padding(horizontal = side * 0.05f, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            DeckKey("◀◀", pressed = false, Modifier.weight(1f)) { onPrevious() }
            DeckKey("▶", pressed = playing, Modifier.weight(1.3f), lit = true) { onPlay() }
            DeckKey("■", pressed = !playing && track != null, Modifier.weight(1f)) { onPause() }
            DeckKey("▶▶", pressed = false, Modifier.weight(1f)) { onNext() }
            DeckKey("A/B", pressed = swapping && flipping, Modifier.weight(1.1f)) { onFlip() }
        }
    }
}

@Composable
private fun DeckKey(label: String, pressed: Boolean, modifier: Modifier, lit: Boolean = false, onClick: () -> Unit) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val down by animateFloatAsState(if (pressed) 1f else 0f, androidx.compose.animation.core.spring(dampingRatio = 0.6f), label = "key")
    val accent = Modern.Accent
    Box(
        modifier
            .fillMaxHeight()
            .graphicsLayer { translationY = down * 6f }
            .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp, topStart = 3.dp, topEnd = 3.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFD9D9DE), Color(0xFFA9A9B2), Color(0xFF7C7C86))))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
            ) {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                com.davoa.musiccollision.player.Sfx.play(com.davoa.musiccollision.player.Sfx.Kind.KEY)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Text(
            label,
            color = if (lit && pressed) accent else Color(0xFF2A2A30),
            fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp),
        )
    }
}

private fun DrawScope.drawDeckBody(bayTop: Float, bayH: Float) {
    val w = size.width
    val h = size.height
    val r = CornerRadius(w * 0.05f)
    drawRoundRect(Color.Black.copy(alpha = 0.5f), Offset(0f, 10f), size, r)
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF34343A), Color(0xFF1E1E22), Color(0xFF151517))), cornerRadius = r)
    // brushed-metal lines
    var y = 4f
    while (y < h) {
        drawLine(Color.White.copy(alpha = 0.025f), Offset(0f, y), Offset(w, y), 1f)
        y += 3f
    }
    drawRoundRect(Brush.linearGradient(listOf(Color(0xFF8E8E96), Color(0xFF3A3A40), Color(0xFF8E8E96))), cornerRadius = r, style = Stroke(3f))
    // brand
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.rgb(200, 200, 210)
        textSize = h * 0.035f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD_ITALIC)
        letterSpacing = 0.1f
    }
    drawContext.canvas.nativeCanvas.drawText("MC-80  STEREO CASSETTE DECK", w * 0.06f, h * 0.07f, paint)
    // tape bay
    drawRoundRect(Color(0xFF0B0B0D), Offset(w * 0.05f, bayTop - 6f), Size(w * 0.9f, bayH + 12f), CornerRadius(14f))
    drawRoundRect(Color(0xFF55555C), Offset(w * 0.05f, bayTop - 6f), Size(w * 0.9f, bayH + 12f), CornerRadius(14f), style = Stroke(2f))
    // keys well
    drawRoundRect(Color(0xFF0E0E10), Offset(w * 0.04f, h * 0.81f), Size(w * 0.92f, h * 0.17f), CornerRadius(10f))
}

private fun DrawScope.drawCounter(positionMs: Long) {
    val w = size.width
    val h = size.height
    val box = Size(w * 0.2f, h * 0.06f)
    val off = Offset(w * 0.75f, h * 0.025f)
    drawRoundRect(Color(0xFF120D04), off, box, CornerRadius(6f))
    val counter = ((positionMs / 1000.0) * 1.7).toInt() % 1000
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.rgb(255, 176, 0)
        textSize = box.height * 0.8f
        typeface = android.graphics.Typeface.MONOSPACE
        setShadowLayer(8f, 0f, 0f, android.graphics.Color.rgb(255, 140, 0))
        textAlign = android.graphics.Paint.Align.CENTER
    }
    drawContext.canvas.nativeCanvas.drawText("%03d".format(counter), off.x + box.width / 2, off.y + box.height * 0.8f, paint)
}

private fun DrawScope.drawVu(y: Float, level: Float, label: String) {
    val w = size.width
    val n = 18
    val left = w * 0.12f
    val width = w * 0.82f
    val cell = width / n
    val lit = (level * n).toInt()
    for (i in 0 until n) {
        val base = when {
            i >= n - 3 -> Color(0xFFFF3B30)
            i >= n - 7 -> Color(0xFFFFC300)
            else -> Color(0xFF34C759)
        }
        val on = i < lit
        drawRoundRect(if (on) base else base.copy(alpha = 0.15f), Offset(left + i * cell, y), Size(cell * 0.75f, size.height * 0.022f), CornerRadius(3f))
    }
    val paint = android.graphics.Paint().apply {
        isAntiAlias = true
        color = android.graphics.Color.rgb(170, 170, 180)
        textSize = size.height * 0.028f
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }
    drawContext.canvas.nativeCanvas.drawText(label, w * 0.06f, y + size.height * 0.022f, paint)
}

private fun DrawScope.drawDoor() {
    val r = CornerRadius(12f)
    drawRoundRect(Color(0xFF0A0A10).copy(alpha = 0.35f), cornerRadius = r)
    // glass reflections
    val sheen = androidx.compose.ui.graphics.Path().apply {
        moveTo(size.width * 0.05f, 0f); lineTo(size.width * 0.3f, 0f); lineTo(size.width * 0.12f, size.height); lineTo(-size.width * 0.1f, size.height); close()
    }
    drawPath(sheen, Color.White.copy(alpha = 0.07f))
    drawRoundRect(Brush.linearGradient(listOf(Color(0xFFB0B0B8), Color(0xFF4A4A52), Color(0xFFB0B0B8))), cornerRadius = r, style = Stroke(5f))
    // little door tab
    drawRoundRect(Color(0xFF8E8E96), Offset(size.width * 0.44f, -6f), Size(size.width * 0.12f, 10f), CornerRadius(4f))
}

/** A simple cartoon hand gripping the cassette's top edge at [grip] (top-centre). */
private fun DrawScope.drawHand(grip: Offset, cassetteWidth: Float, closed: Float) {
    val s = cassetteWidth / 300f
    val skin = Color(0xFFF2C29B)
    val skinDark = Color(0xFFD9A27A)
    val sleeve = Modern.Accent2
    // forearm + sleeve (from far above)
    drawRoundRect(skin, Offset(grip.x - 28 * s, grip.y - 420 * s), Size(56 * s, 330 * s), CornerRadius(26 * s))
    drawRoundRect(sleeve, Offset(grip.x - 40 * s, grip.y - 600 * s), Size(80 * s, 420 * s), CornerRadius(30 * s))
    drawRoundRect(Color.White.copy(alpha = 0.9f), Offset(grip.x - 42 * s, grip.y - 200 * s), Size(84 * s, 16 * s), CornerRadius(8 * s))
    // palm (behind the cassette edge)
    drawRoundRect(Brush.verticalGradient(listOf(skin, skinDark)), Offset(grip.x - 62 * s, grip.y - 110 * s), Size(124 * s, 100 * s), CornerRadius(40 * s))
    // fingers wrap over the edge; when closed they reach further down onto the label
    val reach = (18 + 22 * closed) * s
    for (i in 0 until 4) {
        val fx = grip.x - 54 * s + i * 30 * s
        drawRoundRect(skin, Offset(fx, grip.y - 30 * s), Size(26 * s, 30 * s + reach + (if (i == 1 || i == 2) 6 * s else 0f)), CornerRadius(13 * s))
        drawRoundRect(skinDark.copy(alpha = 0.6f), Offset(fx + 4 * s, grip.y + reach - 4 * s), Size(18 * s, 8 * s), CornerRadius(4 * s))
    }
    // thumb on the side
    drawRoundRect(skin, Offset(grip.x + 58 * s, grip.y - 70 * s), Size(30 * s, 70 * s + reach * 0.6f), CornerRadius(15 * s))
}
