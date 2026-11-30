package com.davoa.musiccollision.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.ui.theme.Saloon
import kotlin.math.sin

/**
 * A full wooden turntable: platter, spinning record with the cover on its label,
 * and a tonearm that lowers onto the record when playing and creeps inward with progress.
 * Tap = play/pause, swipe left/right = next/previous.
 */
@Composable
fun Turntable(
    playing: Boolean,
    progress: Float,
    buffering: Boolean = false,
    coverPath: String?,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spin = rememberSpinAngle(playing)
    val cover = rememberCover(coverPath)
    // rest → hover above the record while loading → on the groove, creeping inward with progress
    val armTarget = when {
        buffering -> 14f
        playing -> 20f + 15f * progress.coerceIn(0f, 1f)
        else -> 2f
    }
    val arm by animateFloatAsState(
        armTarget,
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessVeryLow),
        label = "tonearm",
    )
    val toggle by rememberUpdatedState(onTogglePlay)
    val next by rememberUpdatedState(onNext)
    val previous by rememberUpdatedState(onPrevious)
    val dragX = remember { mutableFloatStateOf(0f) }

    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(16.dp, RoundedCornerShape(18.dp))
            .graphicsLayer { translationX = dragX.floatValue * 0.25f }
            .pointerInput(Unit) { detectTapGestures(onTap = { toggle() }) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragX.floatValue < -140f -> next()
                            dragX.floatValue > 140f -> previous()
                        }
                        dragX.floatValue = 0f
                    },
                    onDragCancel = { dragX.floatValue = 0f },
                ) { _, delta -> dragX.floatValue += delta }
            },
    ) {
        // plinth
        Canvas(Modifier.fillMaxSize()) { drawPlinth() }
        // strobe dots on the platter rim (rotate with the platter)
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationZ = spin.floatValue
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(RECORD_CX, RECORD_CY)
                },
        ) {
            val c = Offset(size.width * RECORD_CX, size.height * RECORD_CY)
            val rr = size.width * (RECORD_R + 0.016f)
            for (i in 0 until 72) {
                val a = Math.toRadians(i * 5.0)
                val p = Offset(c.x + (rr * kotlin.math.cos(a)).toFloat(), c.y + (rr * kotlin.math.sin(a)).toFloat())
                drawCircle(if (i % 2 == 0) Saloon.Brass else Saloon.BrassDim.copy(alpha = 0.5f), size.width * 0.0045f, p)
            }
        }
        // platter + record (rotating around its own center)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val side = maxWidth * (RECORD_R * 2)
            Canvas(
                Modifier
                    .offset(x = maxWidth * (RECORD_CX - RECORD_R), y = maxHeight * RECORD_CY - side / 2)
                    .size(side)
                    .graphicsLayer { rotationZ = spin.floatValue },
            ) {
                drawCircle(Color.Black.copy(alpha = 0.6f), size.minDimension / 2)
                drawVinyl(cover)
            }
        }
        // static light reflection over the record
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width * RECORD_CX, size.height * RECORD_CY)
            val r = size.width * RECORD_R
            drawCircle(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.07f), Color.Transparent),
                    start = c - Offset(r, r),
                    end = c + Offset(r, r),
                ),
                r,
                c,
            )
        }
        // tonearm
        Canvas(Modifier.fillMaxSize()) { drawTonearm(arm) }
    }
}

private const val RECORD_CX = 0.45f
private const val RECORD_CY = 0.5f
private const val RECORD_R = 0.39f

private fun DrawScope.drawPlinth() {
    val corner = CornerRadius(18.dp.toPx())
    // walnut body
    drawRoundRect(
        Brush.linearGradient(listOf(Saloon.WoodLight, Saloon.Wood, Saloon.WoodDark), start = Offset.Zero, end = Offset(size.width, size.height)),
        cornerRadius = corner,
    )
    // grain
    for (i in 0 until 18) {
        val y = size.height * (i + 0.5f) / 18f
        val amp = 3f + (i % 4)
        var x = 0f
        var prev = Offset(0f, y)
        while (x <= size.width) {
            val p = Offset(x, y + sin(x * 0.02f + i) * amp)
            drawLine(Saloon.WoodDarkest.copy(alpha = 0.18f), prev, p, 1.2f)
            prev = p
            x += 10f
        }
    }
    // brass trim
    drawRoundRect(
        Brush.linearGradient(listOf(Saloon.BrassDim, Saloon.Brass, Saloon.Cream, Saloon.Brass, Saloon.BrassDim)),
        cornerRadius = corner,
        style = Stroke(3.dp.toPx()),
    )
    // platter well
    val c = Offset(size.width * RECORD_CX, size.height * RECORD_CY)
    drawCircle(Saloon.WoodDarkest, size.width * (RECORD_R + 0.03f), c)
    drawCircle(Saloon.BrassDim, size.width * (RECORD_R + 0.03f), c, style = Stroke(2.dp.toPx()))
    // speed knob
    val knob = Offset(size.width * 0.12f, size.height * 0.9f)
    drawCircle(Saloon.WoodDarkest, size.width * 0.045f, knob)
    drawCircle(Brush.radialGradient(listOf(Saloon.Cream, Saloon.Brass, Saloon.BrassDim), center = knob - Offset(4f, 4f), radius = size.width * 0.05f), size.width * 0.035f, knob)
}

private fun DrawScope.drawTonearm(angle: Float) {
    val w = size.width
    val pivot = Offset(w * 0.9f, size.height * 0.1f)
    val length = w * 0.75f
    // base
    drawCircle(Color.Black.copy(alpha = 0.45f), w * 0.075f, pivot + Offset(3f, 4f))
    drawCircle(Brush.radialGradient(listOf(Saloon.Cream, Saloon.Brass, Saloon.BrassDim), center = pivot - Offset(6f, 6f), radius = w * 0.09f), w * 0.07f, pivot)
    drawCircle(Saloon.WoodDarkest, w * 0.025f, pivot)

    rotate(angle, pivot) {
        // counterweight
        drawRoundRect(
            Brush.verticalGradient(listOf(Saloon.Vinyl, Saloon.VinylGroove)),
            topLeft = Offset(pivot.x - w * 0.035f, pivot.y - w * 0.13f),
            size = Size(w * 0.07f, w * 0.08f),
            cornerRadius = CornerRadius(6f),
        )
        // shadow of the arm
        drawLine(Color.Black.copy(alpha = 0.35f), pivot + Offset(5f, 6f), Offset(pivot.x + 5f, pivot.y + length * 0.86f + 6f), w * 0.022f, StrokeCap.Round)
        // arm
        drawLine(
            Brush.horizontalGradient(listOf(Saloon.BrassDim, Saloon.Cream, Saloon.Brass), startX = pivot.x - 6f, endX = pivot.x + 6f),
            pivot,
            Offset(pivot.x, pivot.y + length * 0.86f),
            w * 0.018f,
            StrokeCap.Round,
        )
        // headshell + needle
        val head = Offset(pivot.x, pivot.y + length * 0.86f)
        drawRoundRect(
            Saloon.Vinyl,
            topLeft = Offset(head.x - w * 0.03f, head.y - w * 0.01f),
            size = Size(w * 0.06f, w * 0.11f),
            cornerRadius = CornerRadius(5f),
        )
        drawRoundRect(
            Saloon.Brass,
            topLeft = Offset(head.x - w * 0.03f, head.y - w * 0.01f),
            size = Size(w * 0.06f, w * 0.11f),
            cornerRadius = CornerRadius(5f),
            style = Stroke(1.5f),
        )
    }
}
