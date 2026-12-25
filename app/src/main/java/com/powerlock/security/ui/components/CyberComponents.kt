package com.powerlock.security.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.powerlock.security.ui.theme.PowerLockColors

@Composable
fun CyberBackground(
    accentColor: Color = PowerLockColors.ElectricBlue,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PowerLockColors.Obsidian)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Top ambient cyber glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.17f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.16f),
                    radius = size.width * 0.9f
                ),
                radius = size.width * 0.9f,
                center = Offset(size.width * 0.5f, size.height * 0.16f)
            )
            // Bottom deep electric blue aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        PowerLockColors.DeepElectricBlue.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.9f),
                    radius = size.width * 0.75f
                ),
                radius = size.width * 0.75f,
                center = Offset(size.width * 0.15f, size.height * 0.9f)
            )
            // Subtle security grid lines
            val step = 48.dp.toPx()
            val gridColor = Color.White.copy(alpha = 0.028f)
            var x = 0f
            while (x < size.width) {
                drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                y += step
            }
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = PowerLockColors.GlassBorderSubtle,
    fillBrush: Brush = Brush.linearGradient(
        colors = listOf(
            Color(0xB8111C31),
            Color(0x8A0A1221)
        )
    ),
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        borderColor,
                        borderColor.copy(alpha = 0.12f)
                    )
                ),
                shape = shape
            )
            .then(clickableModifier)
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun PowerLockLogo(
    size: Dp = 44.dp,
    accentColor: Color = PowerLockColors.ElectricBlue,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Shield outline
        val shield = Path().apply {
            moveTo(w * 0.5f, h * 0.06f)
            lineTo(w * 0.88f, h * 0.22f)
            lineTo(w * 0.88f, h * 0.50f)
            cubicTo(w * 0.88f, h * 0.72f, w * 0.70f, h * 0.87f, w * 0.5f, h * 0.94f)
            cubicTo(w * 0.30f, h * 0.87f, w * 0.12f, h * 0.72f, w * 0.12f, h * 0.50f)
            lineTo(w * 0.12f, h * 0.22f)
            close()
        }
        drawPath(
            path = shield,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF152946),
                    Color(0xFF0A1424)
                )
            )
        )
        drawPath(
            path = shield,
            color = accentColor,
            style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        )

        // Power arc inside shield
        val arcSize = w * 0.36f
        drawArc(
            color = accentColor,
            startAngle = -55f,
            sweepAngle = 290f,
            useCenter = false,
            topLeft = Offset((w - arcSize) / 2f, h * 0.34f),
            size = Size(arcSize, arcSize),
            style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
        )

        // Power stem
        drawLine(
            color = PowerLockColors.VerifiedMint,
            start = Offset(w * 0.5f, h * 0.28f),
            end = Offset(w * 0.5f, h * 0.49f),
            strokeWidth = w * 0.06f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ProtectionGauge(
    score: Int,
    isProtected: Boolean,
    statusLabel: String,
    tierLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedScore by animateFloatAsState(
        targetValue = score.coerceIn(0, 100) / 100f,
        animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
        label = "gauge_score"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val radarRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isProtected) 6000 else 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_rotation"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.20f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier.size(240.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 14.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - stroke

            // Soft outer aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = pulseAlpha * 0.55f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension / 2f
                ),
                radius = size.minDimension / 2f,
                center = center
            )

            // Rotating dashed telemetry ring
            rotate(degrees = radarRotation, pivot = center) {
                val segments = 24
                for (i in 0 until segments) {
                    if (i % 2 == 0) {
                        drawArc(
                            color = accentColor.copy(alpha = 0.22f),
                            startAngle = i * (360f / segments),
                            sweepAngle = 7f,
                            useCenter = false,
                            topLeft = Offset(stroke * 0.28f, stroke * 0.28f),
                            size = Size(size.width - stroke * 0.56f, size.height - stroke * 0.56f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }

            // Inner glass disc
            drawCircle(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xD90E192D),
                        Color(0xE6060C18)
                    )
                ),
                radius = radius - stroke * 0.7f,
                center = center
            )

            // Track arc
            val arcTopLeft = Offset(stroke * 1.1f, stroke * 1.1f)
            val arcSize = Size(size.width - stroke * 2.2f, size.height - stroke * 2.2f)
            drawArc(
                color = Color.White.copy(alpha = 0.08f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )

            // Progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.65f),
                        accentColor,
                        if (isProtected) PowerLockColors.VerifiedMint else PowerLockColors.AlertRed,
                        accentColor
                    )
                ),
                startAngle = 135f,
                sweepAngle = 270f * animatedScore,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            StatusPill(text = tierLabel, color = accentColor)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$score%",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = PowerLockColors.TextPrimary
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = PowerLockColors.TextPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = PowerLockColors.TextSecondary
            )
        }
    }
}

@Composable
fun CyberPrimaryButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    accentColor: Color = PowerLockColors.ElectricBlue,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = accentColor,
            contentColor = PowerLockColors.Obsidian,
            disabledContainerColor = accentColor.copy(alpha = 0.2f),
            disabledContentColor = PowerLockColors.TextMuted
        ),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CyberDangerOutlineButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.2.dp,
            color = if (enabled) PowerLockColors.AlertRed.copy(alpha = 0.75f) else PowerLockColors.TextMuted.copy(alpha = 0.3f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = PowerLockColors.AlertRed.copy(alpha = 0.12f),
            contentColor = PowerLockColors.AlertRed,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = PowerLockColors.TextMuted
        ),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
