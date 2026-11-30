package com.davoa.musiccollision.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PlayerIcon { PLAY, PAUSE, NEXT, PREVIOUS, SHUFFLE, REPEAT, REPEAT_ONE, QUEUE, SHELF, RECORD, SETTINGS, CLOSE }

/** Hand-drawn icons, so no icon library is needed. */
@Composable
fun PlayerIconView(icon: PlayerIcon, color: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { drawIcon(icon, color) }
}

private fun DrawScope.drawIcon(icon: PlayerIcon, color: Color) {
    val w = size.width
    val h = size.height
    val line = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
    fun tri(x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) =
        drawPath(Path().apply { moveTo(x1, y1); lineTo(x2, y2); lineTo(x3, y3); close() }, color)

    when (icon) {
        PlayerIcon.PLAY -> tri(w * 0.24f, h * 0.12f, w * 0.88f, h * 0.5f, w * 0.24f, h * 0.88f)
        PlayerIcon.PAUSE -> {
            drawRoundRect(color, Offset(w * 0.2f, h * 0.14f), Size(w * 0.2f, h * 0.72f), CornerRadius(3f))
            drawRoundRect(color, Offset(w * 0.6f, h * 0.14f), Size(w * 0.2f, h * 0.72f), CornerRadius(3f))
        }
        PlayerIcon.NEXT -> {
            tri(w * 0.15f, h * 0.18f, w * 0.68f, h * 0.5f, w * 0.15f, h * 0.82f)
            drawRoundRect(color, Offset(w * 0.72f, h * 0.18f), Size(w * 0.12f, h * 0.64f), CornerRadius(2f))
        }
        PlayerIcon.PREVIOUS -> {
            tri(w * 0.85f, h * 0.18f, w * 0.32f, h * 0.5f, w * 0.85f, h * 0.82f)
            drawRoundRect(color, Offset(w * 0.16f, h * 0.18f), Size(w * 0.12f, h * 0.64f), CornerRadius(2f))
        }
        PlayerIcon.SHUFFLE -> {
            drawPath(Path().apply {
                moveTo(w * 0.1f, h * 0.28f); cubicTo(w * 0.45f, h * 0.28f, w * 0.45f, h * 0.72f, w * 0.78f, h * 0.72f)
            }, color, style = line)
            drawPath(Path().apply {
                moveTo(w * 0.1f, h * 0.72f); cubicTo(w * 0.45f, h * 0.72f, w * 0.45f, h * 0.28f, w * 0.78f, h * 0.28f)
            }, color, style = line)
            tri(w * 0.76f, h * 0.14f, w * 0.95f, h * 0.28f, w * 0.76f, h * 0.42f)
            tri(w * 0.76f, h * 0.58f, w * 0.95f, h * 0.72f, w * 0.76f, h * 0.86f)
        }
        PlayerIcon.REPEAT, PlayerIcon.REPEAT_ONE -> {
            drawRoundRect(color, Offset(w * 0.12f, h * 0.26f), Size(w * 0.76f, h * 0.48f), CornerRadius(w * 0.16f), style = line)
            tri(w * 0.5f, h * 0.12f, w * 0.68f, h * 0.26f, w * 0.5f, h * 0.4f)
            if (icon == PlayerIcon.REPEAT_ONE) {
                drawCircle(color, w * 0.14f, Offset(w * 0.5f, h * 0.5f))
            }
        }
        PlayerIcon.QUEUE -> {
            for (i in 0..2) {
                val y = h * (0.24f + i * 0.22f)
                drawLine(color, Offset(w * 0.12f, y), Offset(w * 0.62f, y), line.width, StrokeCap.Round)
            }
            tri(w * 0.7f, h * 0.56f, w * 0.92f, h * 0.7f, w * 0.7f, h * 0.84f)
        }
        PlayerIcon.SHELF -> {
            // stack of record sleeves
            for (i in 0..2) {
                drawRoundRect(color, Offset(w * (0.14f + i * 0.1f), h * (0.12f + i * 0.08f)), Size(w * 0.56f, h * 0.7f), CornerRadius(3f), style = Stroke(w * 0.07f))
            }
        }
        PlayerIcon.RECORD -> {
            drawCircle(color, w * 0.42f, Offset(w / 2, h / 2), style = Stroke(w * 0.08f))
            drawCircle(color, w * 0.26f, Offset(w / 2, h / 2), style = Stroke(w * 0.04f))
            drawCircle(color, w * 0.1f, Offset(w / 2, h / 2))
        }
        PlayerIcon.SETTINGS -> {
            // sheriff star
            val path = Path()
            for (i in 0 until 10) {
                val a = Math.toRadians((-90 + i * 36).toDouble())
                val r = if (i % 2 == 0) w * 0.46f else w * 0.2f
                val x = w / 2 + (r * kotlin.math.cos(a)).toFloat()
                val y = h / 2 + (r * kotlin.math.sin(a)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color, style = Stroke(w * 0.08f))
        }
        PlayerIcon.CLOSE -> {
            drawLine(color, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), line.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), line.width, StrokeCap.Round)
        }
    }
}
