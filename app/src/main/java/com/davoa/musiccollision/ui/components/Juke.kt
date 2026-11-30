package com.davoa.musiccollision.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.davoa.musiccollision.ui.theme.BadgeFont
import com.davoa.musiccollision.ui.theme.Juke
import com.davoa.musiccollision.ui.theme.NeonFont
import com.davoa.musiccollision.ui.theme.ScriptFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------
// Background
// ---------------------------------------------------------------------------

/** Midnight cabinet with faint atomic-age starbursts and boomerangs. */
fun Modifier.jukeBackground(): Modifier = this.drawWithCache {
    val rnd = Random(1955)
    val stars = List(14) {
        Triple(Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), 10f + rnd.nextFloat() * 22f, rnd.nextInt(4))
    }
    val booms = List(8) {
        Triple(Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height), 30f + rnd.nextFloat() * 30f, rnd.nextFloat() * 360f)
    }
    val base = Brush.verticalGradient(listOf(Juke.NightRaised, Juke.Night, Color(0xFF07050F)))
    val haze = Brush.radialGradient(
        listOf(Juke.NeonPink.copy(alpha = 0.10f), Color.Transparent),
        center = Offset(size.width * 0.5f, size.height * 0.15f),
        radius = size.width * 1.1f,
    )
    onDrawBehind {
        drawRect(base)
        drawRect(haze)
        booms.forEach { (c, len, angle) -> drawBoomerang(c, len, angle, Juke.NeonCyan.copy(alpha = 0.05f)) }
        stars.forEach { (c, r, colorIdx) -> drawStarburst(c, r, Juke.NeonCycle[colorIdx].copy(alpha = 0.10f)) }
    }
}

private fun DrawScope.drawStarburst(c: Offset, r: Float, color: Color) {
    for (i in 0 until 8) {
        val a = Math.toRadians(i * 45.0)
        val len = if (i % 2 == 0) r else r * 0.55f
        drawLine(color, c, Offset(c.x + (len * cos(a)).toFloat(), c.y + (len * sin(a)).toFloat()), 2f, StrokeCap.Round)
    }
    drawCircle(color, r * 0.12f, c)
}

private fun DrawScope.drawBoomerang(c: Offset, len: Float, angle: Float, color: Color) {
    rotate(angle, c) {
        val p = Path().apply {
            moveTo(c.x - len, c.y)
            quadraticTo(c.x, c.y - len * 0.7f, c.x + len, c.y)
            quadraticTo(c.x, c.y - len * 0.25f, c.x - len, c.y)
            close()
        }
        drawPath(p, color)
    }
}

// ---------------------------------------------------------------------------
// Chrome & neon
// ---------------------------------------------------------------------------

/** Polished chrome bezel. */
fun Modifier.chromeFrame(corner: Dp = 14.dp, width: Dp = 3.dp): Modifier = this.drawBehind {
    val w = width.toPx()
    val r = corner.toPx()
    drawRoundRect(
        Brush.linearGradient(listOf(Juke.Chrome, Juke.ChromeDark, Juke.Chrome, Juke.ChromeMid, Juke.Chrome), start = Offset.Zero, end = Offset(size.width, size.height)),
        Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(r), style = Stroke(w),
    )
    drawRoundRect(
        Color.White.copy(alpha = 0.35f),
        Offset(w * 1.5f, w * 1.5f), Size(size.width - w * 3, size.height - w * 3), CornerRadius((r - w).coerceAtLeast(0f)), style = Stroke(1f),
    )
}

/** Glowing neon tube outline. */
fun Modifier.neonOutline(color: Color, corner: Dp = 16.dp, intensity: Float = 1f): Modifier = this.drawBehind {
    val r = CornerRadius(corner.toPx())
    for (i in 4 downTo 1) {
        drawRoundRect(color.copy(alpha = 0.07f * intensity * (5 - i)), cornerRadius = r, style = Stroke(i * 4.dp.toPx()))
    }
    drawRoundRect(Color.White.copy(alpha = 0.85f * intensity), cornerRadius = r, style = Stroke(1.2.dp.toPx()))
    drawRoundRect(color.copy(alpha = intensity), cornerRadius = r, style = Stroke(2.5.dp.toPx()))
}

/** Springy press feedback. */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "press")
    val haptics = LocalHapticFeedback.current
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, enabled = enabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

fun glow(color: Color, radius: Float = 22f) = Shadow(color, Offset.Zero, radius)

/** Flickering neon sign "MUSIC COLLISION". */
@Composable
fun NeonSign(modifier: Modifier = Modifier, fontSize: TextUnit = 30.sp, subtitle: String? = "★ JUKEBOX · EST. 2026 ★") {
    val flicker = remember { mutableFloatStateOf(1f) }
    LaunchedEffect(Unit) {
        val rnd = Random(7)
        while (isActive) {
            delay(2500L + rnd.nextLong(4500))
            repeat(2 + rnd.nextInt(3)) {
                flicker.floatValue = 0.25f + rnd.nextFloat() * 0.3f
                delay(45L + rnd.nextLong(70))
                flicker.floatValue = 1f
                delay(60L + rnd.nextLong(90))
            }
        }
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "MUSIC COLLISION",
            modifier = Modifier.graphicsLayer { alpha = flicker.floatValue },
            style = TextStyle(
                fontFamily = NeonFont,
                fontSize = fontSize,
                color = Juke.NeonRed.copy(alpha = 0.95f),
                shadow = glow(Juke.NeonRed, 28f),
                textAlign = TextAlign.Center,
            ),
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = TextStyle(
                    fontFamily = BadgeFont,
                    fontSize = 10.sp,
                    letterSpacing = 3.sp,
                    color = Juke.NeonCyan,
                    shadow = glow(Juke.NeonCyan, 14f),
                ),
            )
        }
    }
}

/** Script heading with a soft neon glow. */
@Composable
fun NeonHeading(text: String, color: Color = Juke.NeonAmber, modifier: Modifier = Modifier, size: TextUnit = 26.sp) {
    Text(
        text,
        modifier = modifier,
        style = TextStyle(fontFamily = ScriptFont, fontSize = size, color = color, shadow = glow(color, 18f)),
    )
}

// ---------------------------------------------------------------------------
// Panels, fields, buttons
// ---------------------------------------------------------------------------

/** Raised cabinet panel with a chrome bezel. */
@Composable
fun ChromePanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .shadow(14.dp, RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Juke.NightRaised, Juke.NightPanel)), RoundedCornerShape(20.dp))
            .chromeFrame(20.dp)
            .padding(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

/** Jukebox title strip: cream card with cherry rules. */
@Composable
fun TitleStrip(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .background(Brush.verticalGradient(listOf(Juke.Cream, Juke.CreamDark)), RoundedCornerShape(6.dp))
            .drawBehind {
                val h = 2.5.dp.toPx()
                drawRect(Juke.Cherry, Offset(0f, 4.dp.toPx()), Size(size.width, h))
                drawRect(Juke.Cherry, Offset(0f, size.height - 4.dp.toPx() - h), Size(size.width, h))
            }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        content = content,
    )
}

@Composable
fun JukeField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leading: String? = null,
    leadingIcon: ImageVector? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = when {
            leadingIcon != null -> { { Icon(leadingIcon, null, tint = Juke.NeonCyan) } }
            leading != null -> { { Text(leading, color = Juke.NeonCyan, fontSize = 18.sp) } }
            else -> null
        },
        trailingIcon = if (value.isNotEmpty() && !password) {
            { Icon(Icons.Rounded.Close, null, tint = Juke.Mist, modifier = Modifier.pressable({ onValueChange("") })) }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        textStyle = MaterialTheme.typography.titleMedium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Juke.Night.copy(alpha = 0.7f),
            unfocusedContainerColor = Juke.Night.copy(alpha = 0.5f),
            focusedBorderColor = Juke.NeonCyan,
            unfocusedBorderColor = Juke.ChromeDark,
            focusedLabelColor = Juke.NeonCyan,
            unfocusedLabelColor = Juke.Mist,
            cursorColor = Juke.NeonCyan,
            focusedTextColor = Juke.Cream,
            unfocusedTextColor = Juke.Cream,
            focusedPlaceholderColor = Juke.InkSoft,
            unfocusedPlaceholderColor = Juke.InkSoft,
        ),
    )
}

enum class ButtonStyle { CHERRY, CHROME, NEON }

/** Bakelite / chrome push button. */
@Composable
fun JukeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.CHERRY,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val active = enabled && !loading
    val shape = RoundedCornerShape(50)
    val (bg, fg) = when (style) {
        ButtonStyle.CHERRY -> Brush.verticalGradient(listOf(Juke.NeonRed, Juke.Cherry, Juke.CherryDark)) to Juke.Cream
        ButtonStyle.CHROME -> Juke.chrome() to Juke.Ink
        ButtonStyle.NEON -> Brush.verticalGradient(listOf(Juke.NightRaised, Juke.Night)) to Juke.NeonCyan
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .shadow(
                if (active) 12.dp else 0.dp, shape,
                ambientColor = if (style == ButtonStyle.CHERRY) Juke.NeonRed else Color.Black,
                spotColor = if (style == ButtonStyle.CHERRY) Juke.NeonRed else Color.Black,
            )
            .background(bg, shape)
            .then(if (style == ButtonStyle.NEON) Modifier.neonOutline(Juke.NeonCyan, 26.dp, 0.8f) else Modifier.border(BorderStroke(2.dp, Juke.chrome()), shape))
            .drawBehind {
                // glossy highlight
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent), endY = size.height * 0.5f),
                    Offset(size.width * 0.06f, 3.dp.toPx()),
                    Size(size.width * 0.88f, size.height * 0.42f),
                    CornerRadius(size.height),
                )
            }
            .graphicsLayer { alpha = if (active) 1f else 0.5f }
            .pressable(onClick, enabled = active),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = fg, strokeWidth = 2.dp)
        } else {
            Text(
                text.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(shadow = if (style == ButtonStyle.NEON) glow(Juke.NeonCyan, 12f) else null),
                color = fg,
            )
        }
    }
}

/** Little chrome selector badge like "A7". */
@Composable
fun SelectorBadge(code: String, lit: Boolean, modifier: Modifier = Modifier) {
    val bg = if (lit) Brush.verticalGradient(listOf(Juke.NeonRed, Juke.Cherry)) else Juke.chrome()
    Box(
        modifier
            .size(width = 40.dp, height = 28.dp)
            .shadow(4.dp, RoundedCornerShape(6.dp))
            .background(bg, RoundedCornerShape(6.dp))
            .border(1.dp, Juke.ChromeDark, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            code,
            style = MaterialTheme.typography.labelMedium.copy(shadow = if (lit) glow(Juke.NeonRed, 14f) else null),
            color = if (lit) Juke.Cream else Juke.Ink,
        )
    }
}

/** A1, A2 … A9, B1 … */
fun selectorCode(index: Int): String {
    val letter = 'A' + (index / 9) % 26
    return "$letter${index % 9 + 1}"
}

@Composable
fun Hint(text: String, color: Color = Juke.Mist, center: Boolean = false) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        textAlign = if (center) TextAlign.Center else TextAlign.Start,
        modifier = if (center) Modifier.fillMaxWidth() else Modifier,
    )
}

@Composable
fun CenteredTitle(text: String, color: Color = Juke.NeonAmber) {
    Text(
        text,
        style = MaterialTheme.typography.displaySmall.copy(shadow = glow(color, 18f)),
        color = color,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
    )
}

/** Animated shimmer for loading placeholders. */
@Composable
fun Modifier.shimmer(): Modifier {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        -1f, 2f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1300)),
        label = "shimmerX",
    )
    return this.drawBehind {
        drawRect(
            Brush.linearGradient(
                listOf(Juke.NightRaised, Juke.ChromeDark.copy(alpha = 0.5f), Juke.NightRaised),
                start = Offset(size.width * x - size.width, 0f),
                end = Offset(size.width * x, size.height),
            ),
        )
    }
}

/** Neon pill notification that slides from the top. */
@Composable
fun NeonToast(message: String?, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    androidx.compose.animation.AnimatedVisibility(
        visible = message != null,
        enter = androidx.compose.animation.slideInVertically { -it * 2 } + androidx.compose.animation.fadeIn(),
        exit = androidx.compose.animation.slideOutVertically { -it * 2 } + androidx.compose.animation.fadeOut(),
        modifier = modifier,
    ) {
        var last by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
        if (message != null) last = message
        androidx.compose.foundation.layout.Row(
            Modifier
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .shadow(16.dp, RoundedCornerShape(50), ambientColor = Juke.NeonCyan, spotColor = Juke.NeonCyan)
                .background(Juke.NightRaised.copy(alpha = 0.96f), RoundedCornerShape(50))
                .neonOutline(Juke.NeonCyan, 50.dp, 0.8f)
                .pressable(onDismiss)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.MusicNote, null, tint = Juke.NeonCyan, modifier = Modifier.size(18.dp))
            androidx.compose.foundation.layout.Spacer(Modifier.size(10.dp))
            Text(last, style = MaterialTheme.typography.bodyMedium, color = Juke.Cream)
        }
    }
}
