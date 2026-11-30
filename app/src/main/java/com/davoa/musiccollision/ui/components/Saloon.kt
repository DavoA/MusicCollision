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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.davoa.musiccollision.ui.theme.BrandFont
import com.davoa.musiccollision.ui.theme.Saloon
import kotlin.math.sin
import kotlin.random.Random

// ---------------------------------------------------------------------------
// Backgrounds & frames
// ---------------------------------------------------------------------------

/** Saloon wall: dark planks with wood grain, brass nails and a soft vignette. */
fun Modifier.woodPlanks(): Modifier = this.drawWithCache {
    val plankH = 76.dp.toPx()
    val rnd = Random(1887)
    val planks = mutableListOf<Pair<Float, Color>>()
    var y = 0f
    while (y < size.height) {
        val shade = rnd.nextFloat()
        planks += y to lerpColor(Saloon.WoodDark, Saloon.Wood, 0.15f + shade * 0.35f)
        y += plankH
    }
    // grain lines per plank
    val grain = Path()
    planks.forEach { (top, _) ->
        repeat(5) {
            val baseY = top + plankH * (0.12f + rnd.nextFloat() * 0.76f)
            val amp = 1.5f + rnd.nextFloat() * 3.5f
            val freq = 0.004f + rnd.nextFloat() * 0.01f
            val phase = rnd.nextFloat() * 6f
            grain.moveTo(0f, baseY)
            var x = 0f
            while (x <= size.width) {
                grain.lineTo(x, baseY + sin(x * freq + phase) * amp)
                x += 12f
            }
        }
    }
    val vignette = Brush.radialGradient(
        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
        center = Offset(size.width / 2, size.height * 0.45f),
        radius = maxOf(size.width, size.height) * 0.8f,
    )
    val nailR = 2.6.dp.toPx()
    val inset = 14.dp.toPx()

    onDrawBehind {
        planks.forEach { (top, color) -> drawRect(color, Offset(0f, top), Size(size.width, plankH)) }
        drawPath(grain, Saloon.WoodDarkest.copy(alpha = 0.35f), style = Stroke(width = 1.2f))
        planks.forEach { (top, _) ->
            // seam
            drawRect(Saloon.WoodDarkest, Offset(0f, top), Size(size.width, 2.dp.toPx()))
            drawRect(Color.White.copy(alpha = 0.04f), Offset(0f, top + 2.dp.toPx()), Size(size.width, 1.dp.toPx()))
            // nails
            val ny = top + plankH / 2
            listOf(inset, size.width - inset).forEach { nx -> drawNail(Offset(nx, ny), nailR) }
        }
        drawRect(vignette)
    }
}

private fun DrawScope.drawNail(c: Offset, r: Float) {
    drawCircle(Color.Black.copy(alpha = 0.5f), r * 1.2f, c + Offset(1f, 1.5f))
    drawCircle(Brush.radialGradient(listOf(Saloon.Cream, Saloon.Brass, Saloon.BrassDim), center = c - Offset(r / 3, r / 3), radius = r * 1.4f), r, c)
}

private fun lerpColor(a: Color, b: Color, t: Float) = Color(
    red = a.red + (b.red - a.red) * t,
    green = a.green + (b.green - a.green) * t,
    blue = a.blue + (b.blue - a.blue) * t,
    alpha = 1f,
)

/** Polished brass frame with rivets in the corners. */
fun Modifier.brassFrame(corner: Float = 10f, rivets: Boolean = true): Modifier = this.drawBehind {
    val stroke = 2.5.dp.toPx()
    val brush = Brush.linearGradient(
        listOf(Saloon.BrassDim, Saloon.Brass, Saloon.Cream.copy(alpha = 0.9f), Saloon.Brass, Saloon.BrassDim),
        start = Offset.Zero,
        end = Offset(size.width, size.height),
    )
    drawRoundRect(brush, Offset(stroke / 2, stroke / 2), Size(size.width - stroke, size.height - stroke), CornerRadius(corner, corner), style = Stroke(stroke))
    if (rivets) {
        val r = 2.5.dp.toPx()
        val i = 7.dp.toPx()
        listOf(Offset(i, i), Offset(size.width - i, i), Offset(i, size.height - i), Offset(size.width - i, size.height - i))
            .forEach { drawNail(it, r) }
    }
}

/** Shrinks a little while pressed — tactile feedback. */
@Composable
fun Modifier.pressable(onClick: () -> Unit, enabled: Boolean = true): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "press")
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

// ---------------------------------------------------------------------------
// Header
// ---------------------------------------------------------------------------

@Composable
fun SaloonHeader(modifier: Modifier = Modifier, subtitle: String = "SALOON · VINYL · EST. 2026") {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "MUSIC COLLISION",
            style = TextStyle(
                fontFamily = BrandFont,
                fontSize = 26.sp,
                letterSpacing = 2.sp,
                color = Saloon.Brass,
                shadow = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = 0.7f), Offset(2f, 3f), 4f),
            ),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(40.dp).height(1.dp).background(Saloon.BrassDim))
            Text(
                "★  $subtitle  ★",
                style = TextStyle(fontFamily = BrandFont, fontSize = 10.sp, letterSpacing = 1.5.sp, color = Saloon.ParchmentDark),
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Box(Modifier.width(40.dp).height(1.dp).background(Saloon.BrassDim))
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("✦", color = Saloon.Brass, fontSize = 12.sp)
        Spacer(Modifier.width(8.dp))
        Text(text.uppercase(), style = MaterialTheme.typography.titleLarge, color = Saloon.Brass)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Saloon.BrassDim, Color.Transparent))))
    }
}

// ---------------------------------------------------------------------------
// Parchment "poster" pieces (login screens, settings cards)
// ---------------------------------------------------------------------------

@Composable
fun ParchmentCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .shadow(10.dp, RoundedCornerShape(4.dp))
            .background(
                Brush.radialGradient(listOf(Saloon.Parchment, Saloon.ParchmentDark), radius = 900f),
                RoundedCornerShape(4.dp),
            )
            .drawBehind {
                // burnt edges
                drawRect(
                    Brush.verticalGradient(listOf(Saloon.InkSoft.copy(alpha = 0.25f), Color.Transparent, Color.Transparent, Saloon.InkSoft.copy(alpha = 0.3f))),
                )
            }
            .border(BorderStroke(1.dp, Saloon.InkSoft.copy(alpha = 0.6f)), RoundedCornerShape(4.dp))
            .padding(6.dp)
            .border(BorderStroke(1.dp, Saloon.InkSoft.copy(alpha = 0.35f)), RoundedCornerShape(2.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
fun PosterTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.displaySmall,
        color = Saloon.Ink,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
fun PosterText(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Saloon.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

@Composable
fun PosterField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = Modifier.fillMaxWidth(),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Saloon.Ink,
            unfocusedTextColor = Saloon.Ink,
            focusedBorderColor = Saloon.Burgundy,
            unfocusedBorderColor = Saloon.InkSoft,
            focusedLabelColor = Saloon.Burgundy,
            unfocusedLabelColor = Saloon.InkSoft,
            cursorColor = Saloon.Burgundy,
        ),
    )
}

/** Wooden-sign field for dark backgrounds. */
@Composable
fun SaloonField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leading: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = leading?.let { { Text(it, color = Saloon.Brass, fontSize = 18.sp) } },
        singleLine = true,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Saloon.WoodDarkest.copy(alpha = 0.6f),
            unfocusedContainerColor = Saloon.WoodDarkest.copy(alpha = 0.45f),
            focusedBorderColor = Saloon.Brass,
            unfocusedBorderColor = Saloon.BrassDim.copy(alpha = 0.7f),
            focusedLabelColor = Saloon.Brass,
            unfocusedLabelColor = Saloon.ParchmentDark,
            cursorColor = Saloon.Brass,
            focusedTextColor = Saloon.Cream,
            unfocusedTextColor = Saloon.Cream,
            focusedPlaceholderColor = Saloon.InkSoft,
            unfocusedPlaceholderColor = Saloon.InkSoft,
        ),
    )
}

@Composable
fun BrassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    container: Color = Saloon.Burgundy,
    content: Color = Saloon.Cream,
) {
    val active = enabled && !loading
    Box(
        modifier
            .fillMaxWidth()
            .height(50.dp)
            .shadow(6.dp, RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(listOf(container.copy(alpha = if (active) 1f else 0.5f), lerpColor(container, Color.Black, 0.35f))),
                RoundedCornerShape(10.dp),
            )
            .brassFrame(corner = 10.dp.value * 2.5f, rivets = false)
            .pressable(onClick, enabled = active),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = content, strokeWidth = 2.dp)
        } else {
            Text(text.uppercase(), style = MaterialTheme.typography.labelLarge, color = content.copy(alpha = if (active) 1f else 0.6f))
        }
    }
}
