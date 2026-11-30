package com.davoa.musiccollision.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.foundation.shape.CircleShape
import com.davoa.musiccollision.ui.theme.Saloon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val coverMemory = android.util.LruCache<String, ImageBitmap>(80)

/** Loads a cover from a local file path or an https URL (Yandex), with a small memory cache. */
@Composable
fun rememberCover(path: String?): ImageBitmap? {
    val bitmap by produceState(path?.let { coverMemory.get(it) }, path) {
        if (path == null) {
            value = null
            return@produceState
        }
        coverMemory.get(path)?.let { value = it; return@produceState }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bmp = if (path.startsWith("http")) {
                    java.net.URL(path).openStream().use { BitmapFactory.decodeStream(it) }
                } else {
                    BitmapFactory.decodeFile(path)
                }
                bmp?.asImageBitmap()?.also { coverMemory.put(path, it) }
            }.getOrNull()
        }
    }
    return bitmap
}

/**
 * A vinyl record. Spins while [spinning] is true; the track cover (if any) is printed on the label.
 */
@Composable
fun VinylRecord(size: Dp, spinning: Boolean, coverPath: String? = null, modifier: Modifier = Modifier) {
    val angle = rememberSpinAngle(spinning)
    val cover = rememberCover(coverPath)
    Canvas(
        modifier
            .size(size)
            .clip(CircleShape)
            .graphicsLayer { rotationZ = angle.floatValue },
    ) {
        drawVinyl(cover)
    }
}

/**
 * Record rotation that speeds up and slows down smoothly like a real turntable
 * (33⅓ rpm ≈ 200°/s at full speed).
 */
@Composable
fun rememberSpinAngle(spinning: Boolean, degreesPerSecond: Float = 200f): MutableFloatState {
    val angle = remember { mutableFloatStateOf(0f) }
    val speed by animateFloatAsState(
        targetValue = if (spinning) 1f else 0f,
        animationSpec = tween(durationMillis = if (spinning) 700 else 1400),
        label = "vinylSpeed",
    )
    val currentSpeed by rememberUpdatedState(speed)
    LaunchedEffect(spinning) {
        var last = 0L
        // Runs while spinning, and after stopping only until the record has coasted to a halt.
        while (isActive && (spinning || currentSpeed > 0.001f)) {
            withFrameNanos { now ->
                if (last != 0L && currentSpeed > 0f) {
                    val dt = (now - last) / 1_000_000_000f
                    angle.floatValue = (angle.floatValue + dt * degreesPerSecond * currentSpeed) % 360f
                }
                last = now
            }
        }
    }
    return angle
}

internal fun DrawScope.drawVinyl(cover: ImageBitmap?) {
    val r = min(size.width, size.height) / 2f
    val c = Offset(size.width / 2f, size.height / 2f)

    drawCircle(Saloon.Vinyl, r, c)
    // grooves
    var gr = r * 0.95f
    while (gr > r * 0.42f) {
        drawCircle(Saloon.VinylGroove, gr, c, style = Stroke(width = 1f))
        gr -= r * 0.045f
    }
    // light reflection
    drawArc(
        brush = Brush.sweepGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Transparent,
                Color.White.copy(alpha = 0.08f), Color.Transparent),
            center = c,
        ),
        startAngle = 0f, sweepAngle = 360f, useCenter = true,
        topLeft = Offset(c.x - r, c.y - r), size = Size(r * 2, r * 2),
    )

    // label
    val labelR = r * 0.36f
    if (cover != null) {
        val labelPath = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(c, labelR))
        }
        drawContext.canvas.save()
        drawContext.canvas.clipPath(labelPath)
        drawImage(
            cover,
            dstOffset = IntOffset((c.x - labelR).toInt(), (c.y - labelR).toInt()),
            dstSize = IntSize((labelR * 2).toInt(), (labelR * 2).toInt()),
        )
        drawContext.canvas.restore()
        drawCircle(Saloon.Brass, labelR, c, style = Stroke(width = r * 0.025f))
    } else {
        drawCircle(Saloon.Burgundy, labelR, c)
        drawCircle(Saloon.Brass, labelR * 0.92f, c, style = Stroke(width = r * 0.012f))
        drawStar(c, labelR * 0.55f, Saloon.Brass)
    }
    // spindle hole
    drawCircle(Saloon.WoodDarkest, r * 0.035f, c)
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    for (i in 0 until 10) {
        val angle = Math.toRadians((-90 + i * 36).toDouble())
        val rr = if (i % 2 == 0) radius else radius * 0.45f
        val x = center.x + (rr * cos(angle)).toFloat()
        val y = center.y + (rr * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}
