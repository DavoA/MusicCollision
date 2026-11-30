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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PlayerIcon { PLAY, PAUSE, NEXT, PREVIOUS }

/** Simple hand-drawn transport icons (no extra icon library needed). */
@Composable
fun PlayerIconView(icon: PlayerIcon, color: Color, size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        when (icon) {
            PlayerIcon.PLAY -> drawPath(Path().apply {
                moveTo(w * 0.22f, h * 0.12f); lineTo(w * 0.88f, h * 0.5f); lineTo(w * 0.22f, h * 0.88f); close()
            }, color)
            PlayerIcon.PAUSE -> {
                val bw = w * 0.24f
                drawRoundRect(color, Offset(w * 0.18f, h * 0.12f), Size(bw, h * 0.76f), CornerRadius(2f))
                drawRoundRect(color, Offset(w * 0.58f, h * 0.12f), Size(bw, h * 0.76f), CornerRadius(2f))
            }
            PlayerIcon.NEXT -> {
                drawPath(Path().apply {
                    moveTo(w * 0.15f, h * 0.15f); lineTo(w * 0.7f, h * 0.5f); lineTo(w * 0.15f, h * 0.85f); close()
                }, color)
                drawRect(color, Offset(w * 0.72f, h * 0.15f), Size(w * 0.13f, h * 0.7f))
            }
            PlayerIcon.PREVIOUS -> {
                drawPath(Path().apply {
                    moveTo(w * 0.85f, h * 0.15f); lineTo(w * 0.3f, h * 0.5f); lineTo(w * 0.85f, h * 0.85f); close()
                }, color)
                drawRect(color, Offset(w * 0.15f, h * 0.15f), Size(w * 0.13f, h * 0.7f))
            }
        }
    }
}
