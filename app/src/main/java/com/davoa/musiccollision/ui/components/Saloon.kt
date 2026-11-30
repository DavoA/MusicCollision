package com.davoa.musiccollision.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.davoa.musiccollision.ui.theme.Saloon

/** Dark wooden planks background. */
fun Modifier.woodPlanks(): Modifier = this
    .background(Saloon.WoodDark)
    .drawBehind {
        val plank = 64.dp.toPx()
        var y = plank
        var i = 0
        while (y < size.height) {
            drawLine(Saloon.WoodDarkest, Offset(0f, y), Offset(size.width, y), strokeWidth = 2.dp.toPx())
            // a few knots / grain lines
            val grainY = y - plank / 2 + (i % 3) * 6f
            drawLine(Saloon.Wood.copy(alpha = 0.35f), Offset(0f, grainY), Offset(size.width, grainY), strokeWidth = 1f)
            y += plank
            i++
        }
    }

@Composable
fun SaloonHeader(modifier: Modifier = Modifier, subtitle: String = "SALOON · VINYL · EST. 2026") {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("★ MUSIC COLLISION ★", style = MaterialTheme.typography.headlineSmall, color = Saloon.Brass)
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(36.dp).height(1.dp).background(Saloon.BrassDim))
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Saloon.ParchmentDark,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
            Box(Modifier.width(36.dp).height(1.dp).background(Saloon.BrassDim))
        }
    }
}

/** An old "wanted"-poster style parchment card. */
@Composable
fun ParchmentCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .background(Saloon.Parchment, RoundedCornerShape(6.dp))
            .border(BorderStroke(3.dp, Saloon.InkSoft), RoundedCornerShape(6.dp))
            .padding(4.dp)
            .border(BorderStroke(1.dp, Saloon.InkSoft.copy(alpha = 0.6f)), RoundedCornerShape(4.dp))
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
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.fillMaxWidth().height(50.dp),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(2.dp, Saloon.Brass),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = container.copy(alpha = 0.5f),
            disabledContentColor = content.copy(alpha = 0.6f),
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = content, strokeWidth = 2.dp)
        } else {
            Text(text.uppercase(), style = MaterialTheme.typography.labelLarge)
        }
    }
}
