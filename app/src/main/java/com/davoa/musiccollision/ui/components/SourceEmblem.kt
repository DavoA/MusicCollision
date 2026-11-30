package com.davoa.musiccollision.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.data.TrackSource
import com.davoa.musiccollision.ui.theme.Juke

/**
 * Source emblem in the jukebox style: an enamel medallion in a chrome rim.
 * Telegram — a paper plane on blue enamel; Yandex Music — a music note on golden-yellow enamel.
 * (Original drawings in the app's style, not the official logos.)
 */
@Composable
fun SourceEmblem(source: TrackSource, size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        when (source) {
            TrackSource.TELEGRAM -> medallion(Color(0xFF4FA3D9), Color(0xFF1F5F8B)) { paperPlane() }
            TrackSource.YANDEX -> medallion(Color(0xFFFFD34D), Color(0xFFE08A00)) { musicNote() }
        }
    }
}

private fun DrawScope.medallion(light: Color, dark: Color, symbol: DrawScope.() -> Unit) {
    val r = size.minDimension / 2
    val c = center
    // drop shadow
    drawCircle(Color.Black.copy(alpha = 0.45f), r, c + Offset(r * 0.08f, r * 0.12f))
    // chrome rim
    drawCircle(
        Brush.linearGradient(listOf(Juke.Chrome, Juke.ChromeMid, Juke.ChromeDark, Juke.Chrome), start = Offset.Zero, end = Offset(size.width, size.height)),
        r, c,
    )
    // enamel
    drawCircle(Brush.radialGradient(listOf(light, dark), center = c - Offset(r * 0.3f, r * 0.35f), radius = r * 1.3f), r * 0.8f, c)
    // glass highlight
    drawCircle(
        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent), startY = c.y - r * 0.8f, endY = c.y),
        r * 0.7f, c - Offset(0f, r * 0.12f),
    )
    symbol()
}

private fun DrawScope.paperPlane() {
    val r = size.minDimension / 2
    val c = center
    rotate(-8f, c) {
        val body = Path().apply {
            moveTo(c.x - r * 0.48f, c.y - r * 0.02f)
            lineTo(c.x + r * 0.45f, c.y - r * 0.38f)
            lineTo(c.x + r * 0.22f, c.y + r * 0.42f)
            lineTo(c.x - r * 0.02f, c.y + r * 0.14f)
            close()
        }
        drawPath(body, Color.White)
        // fold line
        drawLine(Color(0xFF9FC9E6), Offset(c.x - r * 0.02f, c.y + r * 0.14f), Offset(c.x + r * 0.45f, c.y - r * 0.38f), r * 0.08f, StrokeCap.Round)
        drawLine(Color(0xFFCFE4F2), Offset(c.x - r * 0.02f, c.y + r * 0.14f), Offset(c.x - r * 0.08f, c.y + r * 0.36f), r * 0.1f, StrokeCap.Round)
    }
}

private fun DrawScope.musicNote() {
    val r = size.minDimension / 2
    val c = center
    val ink = Color(0xFF2B1A0E)
    // two heads
    drawOval(ink, Offset(c.x - r * 0.45f, c.y + r * 0.12f), Size(r * 0.36f, r * 0.28f))
    drawOval(ink, Offset(c.x + r * 0.05f, c.y + r * 0.02f), Size(r * 0.36f, r * 0.28f))
    // stems
    drawLine(ink, Offset(c.x - r * 0.1f, c.y + r * 0.24f), Offset(c.x - r * 0.1f, c.y - r * 0.4f), r * 0.09f)
    drawLine(ink, Offset(c.x + r * 0.4f, c.y + r * 0.14f), Offset(c.x + r * 0.4f, c.y - r * 0.5f), r * 0.09f)
    // beam
    drawPath(Path().apply {
        moveTo(c.x - r * 0.14f, c.y - r * 0.4f)
        lineTo(c.x + r * 0.44f, c.y - r * 0.52f)
        lineTo(c.x + r * 0.44f, c.y - r * 0.36f)
        lineTo(c.x - r * 0.14f, c.y - r * 0.24f)
        close()
    }, ink)
    drawCircle(Color.White.copy(alpha = 0.25f), r * 0.82f, c, style = Stroke(r * 0.04f))
}
