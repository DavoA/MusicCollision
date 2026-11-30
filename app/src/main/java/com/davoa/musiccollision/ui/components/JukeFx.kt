package com.davoa.musiccollision.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.launch
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.ui.theme.Juke
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------
// Shared animation helpers
// ---------------------------------------------------------------------------

/** Slowly cycles through the neon colours (red → amber → cyan → pink). */
@Composable
fun rememberNeonColor(periodMs: Int = 12_000): State<Color> {
    val t = rememberInfiniteTransition(label = "neon")
    val phase = t.animateFloat(0f, 4f, infiniteRepeatable(tween(periodMs, easing = LinearEasing)), label = "phase")
    return remember {
        object : State<Color> {
            override val value: Color
                get() {
                    val p = phase.value
                    val i = p.toInt() % 4
                    return lerp(Juke.NeonCycle[i], Juke.NeonCycle[(i + 1) % 4], p - p.toInt())
                }
        }
    }
}

/** Music-like level 0..1 while playing (decorative — real levels would need the microphone permission). */
@Composable
fun rememberFakeLevel(playing: Boolean, seed: Int = 1): State<Float> {
    val level = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        val rnd = Random(seed)
        var smooth = level.floatValue
        while (isActive && (playing || smooth > 0.01f)) {
            withFrameMillis { now ->
                val target = if (playing) {
                    0.3f + 0.5f * abs(sin(now / 240.0 + seed)).toFloat() + rnd.nextFloat() * 0.2f
                } else 0f
                smooth += (target - smooth) * 0.14f
                level.floatValue = smooth
            }
        }
    }
    return level
}

// ---------------------------------------------------------------------------
// Bubble tubes along the screen edges (classic jukebox side pillars)
// ---------------------------------------------------------------------------

private class Bubble(var y: Float, val x: Float, val r: Float, val speed: Float)

@Composable
fun BubbleTubes(modifier: Modifier = Modifier, tubeWidth: Dp = 7.dp) {
    val neon by rememberNeonColor()
    val bubbles = remember {
        val rnd = Random(3)
        List(2) { List(9) { Bubble(rnd.nextFloat(), 0.3f + rnd.nextFloat() * 0.4f, 0.25f + rnd.nextFloat() * 0.2f, 0.05f + rnd.nextFloat() * 0.07f) } }
    }
    val tick = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (isActive) {
            withFrameMillis { now ->
                val dt = if (last == 0L) 0f else (now - last) / 1000f
                last = now
                bubbles.forEach { side -> side.forEach { b -> b.y -= b.speed * dt; if (b.y < -0.02f) b.y = 1.02f } }
                tick.longValue = now
            }
        }
    }
    Canvas(modifier.fillMaxSize()) {
        tick.longValue
        val w = tubeWidth.toPx()
        listOf(0f, size.width - w).forEachIndexed { side, x ->
            // glow
            drawRect(Brush.horizontalGradient(listOf(Color.Transparent, neon.copy(alpha = 0.22f), Color.Transparent), startX = x - w * 2, endX = x + w * 3), Offset(x - w * 2, 0f), Size(w * 5, size.height))
            // glass tube
            drawRoundRect(Brush.horizontalGradient(listOf(neon.copy(alpha = 0.55f), Color.White.copy(alpha = 0.6f), neon.copy(alpha = 0.55f)), startX = x, endX = x + w), Offset(x, 0f), Size(w, size.height), CornerRadius(w / 2))
            bubbles[side].forEach { b ->
                drawCircle(Color.White.copy(alpha = 0.75f), w * b.r, Offset(x + w * b.x, b.y * size.height))
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Equalizer bars & speaker grille
// ---------------------------------------------------------------------------

@Composable
fun EqualizerBars(playing: Boolean, color: Color = Juke.NeonCyan, height: Dp = 14.dp, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "eq")
    val bars = listOf(420, 300, 520, 360).mapIndexed { i, d ->
        t.animateFloat(0.2f, 1f, infiniteRepeatable(tween(d, delayMillis = i * 60, easing = LinearEasing), RepeatMode.Reverse), label = "bar$i")
    }
    val level by animateFloatAsState(if (playing) 1f else 0f, tween(400), label = "eqLevel")
    Canvas(modifier.width(height * 1.2f).height(height)) {
        val w = size.width / (bars.size * 2 - 1)
        bars.forEachIndexed { i, b ->
            val h = size.height * (0.2f + 0.8f * b.value * level)
            drawRoundRect(color, Offset(i * w * 2, size.height - h), Size(w, h), CornerRadius(w / 2))
        }
    }
}

/** Chrome speaker grille whose light pulses with the music. */
@Composable
fun SpeakerGrille(playing: Boolean, modifier: Modifier = Modifier) {
    val level by rememberFakeLevel(playing, seed = 3)
    val neon by rememberNeonColor()
    Canvas(modifier) {
        val corner = CornerRadius(18.dp.toPx())
        drawRoundRect(Brush.verticalGradient(listOf(Juke.Night, Color(0xFF05030B))), cornerRadius = corner)
        // light behind the grille
        drawRoundRect(
            Brush.radialGradient(listOf(neon.copy(alpha = 0.15f + 0.55f * level), Color.Transparent), center = center, radius = size.width * (0.35f + 0.25f * level)),
            cornerRadius = corner,
        )
        // vertical chrome bars
        val bars = 17
        val gap = size.width / (bars + 1)
        for (i in 1..bars) {
            val x = gap * i
            drawLine(Juke.chrome(false), Offset(x, 8.dp.toPx()), Offset(x, size.height - 8.dp.toPx()), 3.dp.toPx(), StrokeCap.Round)
        }
        // centre emblem: a chrome V
        val v = Path().apply {
            moveTo(center.x - size.height * 0.28f, size.height * 0.22f)
            lineTo(center.x, size.height * 0.8f)
            lineTo(center.x + size.height * 0.28f, size.height * 0.22f)
        }
        drawPath(v, Juke.chrome(), style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
        drawRoundRect(Juke.chrome(), cornerRadius = corner, style = Stroke(3.dp.toPx()))
    }
}

// ---------------------------------------------------------------------------
// The jukebox deck: arched window with neon outline, chrome platter, tonearm,
// and a stack of records waiting in the magazine.
// ---------------------------------------------------------------------------

@Composable
fun JukeboxDeck(
    playing: Boolean,
    buffering: Boolean,
    progress: Float,
    coverPath: String?,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
    spectrum: FloatArray? = null,
) {
    val neon by rememberNeonColor()
    val spin = rememberSpinAngle(playing)
    val scope = rememberCoroutineScope()
    val toggle by rememberUpdatedState(onTogglePlay)
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)

    // Horizontal swipe of the record: follows the finger (with a "scratch" spin),
    // flies off the platter, the next record slides in from the other side and lands with a bounce.
    val swipe = remember { Animatable(0f) }
    var switching by remember { mutableStateOf(false) }
    val lifted = switching || abs(swipe.value) > 6f

    val armTarget = when {
        lifted -> 0f
        buffering -> 14f
        playing -> 20f + 15f * progress.coerceIn(0f, 1f)
        else -> 2f
    }
    val arm by animateFloatAsState(
        armTarget,
        if (lifted) spring(stiffness = Spring.StiffnessMedium) else spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "arm",
    )
    val cover = rememberCover(coverPath)

    // jukebox sounds: a coin when the music starts, the needle when it lands on a record
    var wasPlaying by remember { mutableStateOf(playing) }
    LaunchedEffect(playing) {
        if (playing && !wasPlaying) {
            com.davoa.musiccollision.player.Sfx.play(com.davoa.musiccollision.player.Sfx.Kind.COIN)
            kotlinx.coroutines.delay(650)
            com.davoa.musiccollision.player.Sfx.play(com.davoa.musiccollision.player.Sfx.Kind.NEEDLE)
        }
        wasPlaying = playing
    }
    var lastCover by remember { mutableStateOf(coverPath) }
    LaunchedEffect(coverPath) {
        if (coverPath != lastCover && playing) {
            kotlinx.coroutines.delay(500)
            com.davoa.musiccollision.player.Sfx.play(com.davoa.musiccollision.player.Sfx.Kind.NEEDLE)
        }
        lastCover = coverPath
    }

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .aspectRatio(0.88f)
            .pointerInput(Unit) { detectTapGestures(onTap = { if (!switching) toggle() }) }
            .pointerInput(Unit) {
                val width = size.width.toFloat()
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            val v = swipe.value
                            if (abs(v) > width * 0.2f) {
                                switching = true
                                val dir = if (v < 0) -1f else 1f
                                swipe.animateTo(dir * width * 1.15f, tween(200, easing = FastOutLinearInEasing))
                                if (dir < 0) next() else previous()
                                swipe.snapTo(-dir * width * 1.15f)
                                swipe.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow))
                                switching = false
                            } else {
                                swipe.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
                            }
                        }
                    },
                    onDragCancel = { scope.launch { swipe.animateTo(0f, spring()) } },
                ) { change, delta ->
                    change.consume()
                    if (!switching) scope.launch { swipe.snapTo(swipe.value + delta) }
                }
            },
    ) {
        val w = maxWidth
        val widthPx = constraints.maxWidth.toFloat()
        // window + platter base
        Canvas(Modifier.fillMaxSize()) { drawDeckWindow(neon) }
        // the record lives inside the glass, so it is clipped by the arch while flying
        val recordSide = w * 0.66f
        val recordTop = maxHeight * 0.18f
        Box(Modifier.fillMaxSize().clip(ArchShape)) {
            Canvas(
                Modifier
                    .offset(x = (w - recordSide) / 2, y = recordTop)
                    .size(recordSide)
                    .graphicsLayer {
                        val f = (abs(swipe.value) / widthPx).coerceIn(0f, 1f)
                        translationX = swipe.value
                        translationY = -f * 30f
                        rotationZ = spin.floatValue + swipe.value * 0.4f
                        scaleX = 1f - f * 0.18f
                        scaleY = 1f - f * 0.18f
                        alpha = 1f - f * 0.5f
                    },
            ) {
                drawCircle(Juke.chrome(), size.minDimension / 2 * 1.04f)
                drawVinyl(cover)
            }
        }
        // magazine of waiting records + tonearm + glass reflection
        Canvas(Modifier.fillMaxSize()) {
            if (spectrum != null) drawSpectrum(spectrum) else drawMagazine()
            drawChromeTonearm(arm, recordCenter = Offset(size.width / 2, size.height * 0.18f + recordSide.toPx() / 2), recordR = recordSide.toPx() / 2)
            drawGlass()
        }
    }
}

/** Inner arch of the jukebox window as a clip shape. */
private val ArchShape = GenericShape { size, _ ->
    val inset = size.width * DECK_INSET
    addPath(archPath(Rect(inset, inset, size.width - inset, size.height - inset)))
}

private const val DECK_INSET = 0.03f

private fun archPath(rect: Rect): Path = Path().apply {
    val r = rect.width / 2
    moveTo(rect.left, rect.bottom)
    lineTo(rect.left, rect.top + r)
    arcTo(Rect(rect.left, rect.top, rect.right, rect.top + rect.width), 180f, 180f, false)
    lineTo(rect.right, rect.bottom)
    close()
}

private fun DrawScope.drawDeckWindow(neon: Color) {
    val outer = Rect(0f, 0f, size.width, size.height)
    val inset = size.width * DECK_INSET
    val inner = Rect(inset, inset, size.width - inset, size.height - inset)
    val outerPath = archPath(outer)
    val innerPath = archPath(inner)
    // cabinet chrome
    drawPath(outerPath, Juke.chrome(false))
    // dark glass interior with a warm glow from below
    drawPath(innerPath, Brush.verticalGradient(listOf(Color(0xFF1C1236), Juke.Night, Color(0xFF2A0F22))))
    clipPath(innerPath) {
        drawCircle(
            Brush.radialGradient(listOf(neon.copy(alpha = 0.35f), Color.Transparent), center = Offset(size.width / 2, size.height * 0.95f), radius = size.width * 0.8f),
            size.width * 0.8f, Offset(size.width / 2, size.height * 0.95f),
        )
        // sunburst rays behind the record
        val c = Offset(size.width / 2, size.height * 0.51f)
        for (i in 0 until 24) {
            rotate(i * 15f, c) {
                drawLine(Juke.NeonAmber.copy(alpha = 0.06f), c, Offset(c.x, c.y - size.height), 10.dp.toPx())
            }
        }
    }
    // neon tube following the arch
    for (i in 4 downTo 1) drawPath(innerPath, neon.copy(alpha = 0.08f * (5 - i)), style = Stroke(i * 5.dp.toPx()))
    drawPath(innerPath, Color.White.copy(alpha = 0.9f), style = Stroke(1.5.dp.toPx()))
    drawPath(innerPath, neon, style = Stroke(3.dp.toPx()))
}

/** Real spectrum as neon bars along the bottom of the window. */
private fun DrawScope.drawSpectrum(levels: FloatArray) {
    val left = size.width * 0.14f
    val width = size.width * 0.72f
    val baseY = size.height * 0.94f
    val maxH = size.height * 0.2f
    val n = levels.size
    val w = width / n
    for (i in 0 until n) {
        val h = maxH * levels[i].coerceIn(0.03f, 1f)
        val color = lerp(Juke.NeonCyan, Juke.NeonPink, i / n.toFloat())
        drawRoundRect(color.copy(alpha = 0.25f), Offset(left + i * w - 1f, baseY - h - 2f), Size(w * 0.75f + 2f, h + 4f), CornerRadius(4f))
        drawRoundRect(color, Offset(left + i * w, baseY - h), Size(w * 0.75f, h), CornerRadius(3f))
    }
    drawRoundRect(Juke.chrome(false), Offset(left - 6f, baseY + 2f), Size(width + 6f, 4.dp.toPx()), CornerRadius(4f))
}

/** Records standing on edge in the changer's magazine at the bottom of the window. */
private fun DrawScope.drawMagazine() {
    val count = 13
    val baseY = size.height * 0.93f
    val h = size.height * 0.13f
    val spacing = size.width * 0.62f / count
    val startX = size.width * 0.19f
    for (i in 0 until count) {
        val x = startX + i * spacing
        drawRoundRect(Juke.Vinyl, Offset(x, baseY - h), Size(spacing * 0.55f, h), CornerRadius(spacing * 0.27f))
        drawRoundRect(Juke.NeonCycle[i % 4].copy(alpha = 0.55f), Offset(x + spacing * 0.15f, baseY - h * 0.62f), Size(spacing * 0.25f, h * 0.25f), CornerRadius(3f))
    }
    drawRoundRect(Juke.chrome(false), Offset(startX - 8f, baseY), Size(size.width * 0.62f + 8f, 5.dp.toPx()), CornerRadius(4f))
}

private fun DrawScope.drawChromeTonearm(angle: Float, recordCenter: Offset, recordR: Float) {
    val pivot = Offset(recordCenter.x + recordR * 1.05f, recordCenter.y - recordR * 0.95f)
    val length = recordR * 1.75f
    drawCircle(Color.Black.copy(alpha = 0.4f), recordR * 0.16f, pivot + Offset(4f, 5f))
    drawCircle(Juke.chrome(), recordR * 0.15f, pivot)
    drawCircle(Juke.NeonRed, recordR * 0.05f, pivot)
    rotate(angle, pivot) {
        drawLine(Color.Black.copy(alpha = 0.35f), pivot + Offset(5f, 6f), Offset(pivot.x + 5f, pivot.y + length + 6f), recordR * 0.05f, StrokeCap.Round)
        drawLine(Juke.chrome(false), pivot, Offset(pivot.x, pivot.y + length), recordR * 0.045f, StrokeCap.Round)
        val head = Offset(pivot.x, pivot.y + length)
        drawRoundRect(Juke.chrome(), Offset(head.x - recordR * 0.07f, head.y - recordR * 0.03f), Size(recordR * 0.14f, recordR * 0.22f), CornerRadius(6f))
        drawCircle(Juke.NeonRed, recordR * 0.025f, Offset(head.x, head.y + recordR * 0.15f))
        // counterweight
        drawRoundRect(Juke.chrome(), Offset(pivot.x - recordR * 0.08f, pivot.y - recordR * 0.32f), Size(recordR * 0.16f, recordR * 0.2f), CornerRadius(6f))
    }
}

private fun DrawScope.drawGlass() {
    val inset = size.width * DECK_INSET
    val inner = archPath(Rect(inset, inset, size.width - inset, size.height - inset))
    clipPath(inner) {
        val sheen = Path().apply {
            moveTo(size.width * 0.1f, 0f)
            lineTo(size.width * 0.32f, 0f)
            lineTo(size.width * 0.12f, size.height)
            lineTo(-size.width * 0.1f, size.height)
            close()
        }
        drawPath(sheen, Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0f))))
    }
}
