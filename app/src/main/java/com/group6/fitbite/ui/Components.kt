package com.group6.fitbite.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState

@Composable
fun PressButton(
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    onClick: () -> Unit,
    enabled: Boolean = true,
    outlined: Boolean = false,
    background: Color = Forest,
    foreground: Color = if (outlined) Forest else Color.White,
    trailing: String? = null,
    height: Dp = 54.dp
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed && enabled) .975f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium), label = "buttonPressScale")
    val buttonModifier = modifier.heightIn(min = height)
        .graphicsLayer { scaleX = scale; scaleY = scale }
    val colors = ButtonDefaults.buttonColors(
        containerColor = background,
        contentColor = foreground,
        disabledContainerColor = Color(0xFFE6E5DE),
        disabledContentColor = Color(0xFF9A9D98)
    )
    if (outlined) {
        OutlinedButton(onClick = onClick, modifier = buttonModifier, enabled = enabled,
            interactionSource = source, shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = foreground),
            contentPadding = PaddingValues(horizontal = if (label.length <= 2) 6.dp else 14.dp, vertical = 10.dp)) {
            Text(label, Modifier.weight(1f, fill = false), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center)
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                Text(trailing, fontSize = 16.sp)
            }
        }
    } else {
        Button(onClick = onClick, modifier = buttonModifier, enabled = enabled,
            interactionSource = source, shape = RoundedCornerShape(20.dp), colors = colors,
            contentPadding = PaddingValues(horizontal = if (label.length <= 2) 6.dp else 14.dp, vertical = 10.dp)) {
            Text(label, Modifier.weight(1f, fill = false), fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center)
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                Text(trailing, fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun CardShell(
    modifier: Modifier = Modifier,
    color: Color = Paper,
    radius: Dp = 24.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(modifier = modifier, shape = RoundedCornerShape(radius),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp), content = content)
}

@Composable
fun FitLogo(size: Dp = 36.dp) {
    Canvas(Modifier.size(size).clip(RoundedCornerShape(size * .32f))) {
        drawRoundRect(Forest, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.toPx()*.32f))
        val scale = this.size.width
        drawCircle(Leaf, radius = scale*.25f,
            center = androidx.compose.ui.geometry.Offset(scale*.49f, scale*.57f))
        val leaf = androidx.compose.ui.graphics.Path().apply {
            moveTo(scale*.48f, scale*.28f)
            cubicTo(scale*.50f, scale*.05f, scale*.72f, scale*.09f, scale*.80f, scale*.17f)
            cubicTo(scale*.70f, scale*.27f, scale*.59f, scale*.30f, scale*.48f, scale*.28f)
        }
        drawPath(leaf, Ink)
    }
}

@Composable
fun TopBar(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 17.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            PressButton("‹", modifier = Modifier.size(44.dp), onClick = onBack,
                outlined = true, height = 44.dp)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Ink)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, fontSize = 12.sp, color = Muted)
            }
        }
        if (action != null) action()
    }
}

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = Muted) {
    Text(text.uppercase(), modifier = modifier, fontSize = 10.sp, lineHeight = 14.sp,
        letterSpacing = 1.25.sp, fontWeight = FontWeight.Bold, color = color)
}

@Composable
fun AccentDot(color: Color = Coral, modifier: Modifier = Modifier.size(8.dp)) {
    Box(modifier.clip(CircleShape).background(color))
}

@Composable
fun NutrientBar(label: String, current: Int, goal: Int, color: Color, unit: String,
    modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState(
        if (goal <= 0) 0f else (current.toFloat()/goal).coerceIn(0f,1f),
        spring(stiffness = Spring.StiffnessLow), label = "nutrientProgress")
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AccentDot(color)
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 11.sp, color = Muted, modifier = Modifier.weight(1f))
            Text("$current", fontSize = 12.sp, color = Ink, fontWeight = FontWeight.Bold)
            Text(" / $goal$unit", fontSize = 10.sp, color = Muted)
        }
        Spacer(Modifier.height(9.dp))
        Canvas(Modifier.fillMaxWidth().height(7.dp)) {
            drawRoundRect(Color(0xFFECEAE1), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height/2))
            drawRoundRect(color, size = androidx.compose.ui.geometry.Size(size.width*fraction,size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height/2))
        }
    }
}

@Composable
fun CalorieRing(current: Int, goal: Int, modifier: Modifier = Modifier, size: Dp = 88.dp,
    onTrack: Color = Color(0xFF426055), progressColor: Color = Leaf) {
    val progress by animateFloatAsState(
        if (goal <= 0) 0f else (current.toFloat()/goal).coerceIn(0f,1f),
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "calorieRingProgress")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            val stroke = 7.dp.toPx()
            drawArc(onTrack, -90f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(progressColor, -90f, progress*360f, false,
                style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text(if (goal > 0) "${(progress*100).toInt()}%" else "—", fontSize = 15.sp,
            color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Tag(text: String, background: Color = PaleGreen, foreground: Color = Forest,
    modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(50), color = background) {
        Text(text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            fontSize = 10.sp, color = foreground, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun RowScope.MacroCard(label: String, value: Int, goal: Int, color: Color, suffix: String) {
    val progress by animateFloatAsState(if (goal <= 0) 0f else (value.toFloat()/goal).coerceIn(0f,1f),
        spring(stiffness = Spring.StiffnessLow), label = "macroProgress")
    CardShell(Modifier.weight(1f), color = Paper, radius = 19.dp) {
        Column(Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AccentDot(color, Modifier.size(7.dp))
                Spacer(Modifier.width(6.dp))
                Text(label, fontSize = 11.sp, color = Muted)
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text("$value", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(" $suffix", fontSize = 9.sp, color = Muted,
                    modifier = Modifier.padding(start = 2.dp, bottom = 2.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text("已记录估算", fontSize = 8.sp, color = Muted)
        }
    }
}

@Composable
fun RoundBadge(text: String, background: Color, foreground: Color, size: Dp = 44.dp) {
    Surface(Modifier.size(size), shape = CircleShape, color = background) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, fontSize = if (text.length <= 2) 20.sp else 11.sp,
                fontWeight = FontWeight.SemiBold, color = foreground, textAlign = TextAlign.Center)
        }
    }
}
