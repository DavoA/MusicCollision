package com.davoa.musiccollision.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.ui.theme.Saloon
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Mote(var x: Float, var y: Float, val r: Float, val speed: Float, val drift: Float, val phase: Float, val alpha: Float)

/** Warm lamp light from the top that gently flickers, like an oil lamp in a saloon. */
@Composable
fun LampGlow(modifier: Modifier = Modifier, tint: Color = Saloon.Whiskey) {
    val t = rememberInfiniteTransition(label = "lamp")
    val flicker by t.animateFloat(
        0.85f, 1f,
        infiniteRepeatable(tween(2300, easing = LinearEasing), RepeatMode.Reverse),
        label = "flicker",
    )
    Canvas(modifier.fillMaxSize()) {
        drawRect(
            Brush.radialGradient(
                listOf(tint.copy(alpha = 0.28f * flicker), tint.copy(alpha = 0.08f * flicker), Color.Transparent),
                center = Offset(size.width / 2, -size.height * 0.05f),
                radius = size.height * 0.75f,
            ),
        )
    }
}

/** Dust floating in the lamp light. Purely decorative and cheap (40 dots). */
@Composable
fun DustMotes(modifier: Modifier = Modifier, count: Int = 40) {
    val motes = remember {
        val rnd = Random(42)
        List(count) {
            Mote(
                x = rnd.nextFloat(), y = rnd.nextFloat(),
                r = 0.6f + rnd.nextFloat() * 1.8f,
                speed = 0.01f + rnd.nextFloat() * 0.025f,
                drift = 0.002f + rnd.nextFloat() * 0.006f,
                phase = rnd.nextFloat() * 6.28f,
                alpha = 0.15f + rnd.nextFloat() * 0.35f,
            )
        }
    }
    val time = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (isActive) {
            withFrameMillis { now ->
                val dt = if (last == 0L) 0f else (now - last) / 1000f
                last = now
                motes.forEach { m ->
                    m.y -= m.speed * dt
                    m.x += sin(now / 1000f + m.phase) * m.drift * dt
                    if (m.y < -0.02f) { m.y = 1.02f; m.x = Random.nextFloat() }
                }
                time.longValue = now
            }
        }
    }
    Canvas(modifier.fillMaxSize()) {
        time.longValue // read to redraw every frame
        motes.forEach { m ->
            val twinkle = 0.6f + 0.4f * sin(time.longValue / 700f + m.phase)
            drawCircle(Saloon.Cream.copy(alpha = m.alpha * twinkle), m.r.dp.toPx(), Offset(m.x * size.width, m.y * size.height))
        }
    }
}

/** Bouncing equalizer bars for the track that is playing. */
@Composable
fun EqualizerBars(playing: Boolean, color: Color = Saloon.Brass, height: Dp = 14.dp, modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "eq")
    val bars = listOf(420, 300, 520, 360).mapIndexed { i, d ->
        t.animateFloat(
            0.2f, 1f,
            infiniteRepeatable(tween(d, delayMillis = i * 60, easing = LinearEasing), RepeatMode.Reverse),
            label = "bar$i",
        )
    }
    val level by animateFloatAsState(if (playing) 1f else 0f, tween(400), label = "eqLevel")
    Row(modifier) {
        Canvas(Modifier.width(height * 1.2f).height(height)) {
            val w = size.width / (bars.size * 2 - 1)
            bars.forEachIndexed { i, b ->
                val h = size.height * (0.2f + 0.8f * b.value * level)
                drawRoundRect(color, Offset(i * w * 2, size.height - h), Size(w, h), CornerRadius(w / 2))
            }
        }
    }
}

/**
 * Analog VU meter with a brass bezel. The level is simulated from music-like noise
 * while playing (real levels would need the microphone permission).
 */
@Composable
fun VuMeter(playing: Boolean, seed: Int, label: String, modifier: Modifier = Modifier) {
    val level = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        var smooth = level.floatValue
        val rnd = Random(seed)
        while (isActive && (playing || smooth > 0.01f)) {
            withFrameMillis { now ->
                val target = if (playing) {
                    val beat = abs(sin(now / 260.0 + seed)).toFloat()
                    0.35f + 0.45f * beat + rnd.nextFloat() * 0.2f
                } else 0f
                smooth += (target - smooth) * 0.12f
                level.floatValue = smooth
            }
        }
    }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // face
        drawRoundRect(Brush.verticalGradient(listOf(Saloon.Parchment, Saloon.ParchmentDark)), cornerRadius = CornerRadius(10f))
        drawRoundRect(
            Brush.linearGradient(listOf(Saloon.BrassDim, Saloon.Cream, Saloon.Brass)),
            cornerRadius = CornerRadius(10f),
            style = Stroke(3.dp.toPx()),
        )
        val pivot = Offset(w / 2, h * 0.95f)
        val radius = h * 0.75f
        // scale
        for (i in 0..10) {
            val a = (-50f + i * 10f) * (PI / 180f).toFloat()
            val red = i >= 8
            val inner = radius * (if (i % 5 == 0) 0.8f else 0.86f)
            drawLine(
                if (red) Saloon.Burgundy else Saloon.Ink,
                Offset(pivot.x + sin(a) * inner, pivot.y - cos(a) * inner),
                Offset(pivot.x + sin(a) * radius, pivot.y - cos(a) * radius),
                strokeWidth = if (i % 5 == 0) 2.5f else 1.5f,
            )
        }
        // needle
        rotate(-50f + 100f * level.floatValue, pivot) {
            drawLine(Saloon.Burgundy, pivot, Offset(pivot.x, pivot.y - radius * 0.95f), 2.5f, StrokeCap.Round)
        }
        drawCircle(Saloon.Ink, 4.dp.toPx(), pivot)
        // label
        drawContext.canvas.nativeCanvas.apply {
            val paint = android.graphics.Paint().apply {
                color = android.graphics.Color.argb(200, 43, 26, 14)
                textSize = h * 0.16f
                textAlign = android.graphics.Paint.Align.CENTER
                isAntiAlias = true
                typeface = android.graphics.Typeface.SERIF
            }
            drawText(label, w / 2, h * 0.42f, paint)
        }
    }
}
