package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElectricYellow
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack

/**
 * Full-bleed futuristic cyber-hacker background with orange/yellow energy core,
 * tactical grid lines, and subtle animated scan beam.
 */
@Composable
fun CyberHudBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hud_bg")
    val scanProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scanline"
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        DeepObsidian,
                        VoidBlack,
                        Color(0xFF120B04),
                        VoidBlack
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right warm orange radial glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        CyberOrange.copy(alpha = 0.16f * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.9f, h * 0.08f),
                    radius = w * 0.85f
                ),
                center = Offset(w * 0.9f, h * 0.08f),
                radius = w * 0.85f
            )

            // Bottom-left electric yellow subtle ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricYellow.copy(alpha = 0.07f * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.1f, h * 0.82f),
                    radius = w * 0.7f
                ),
                center = Offset(w * 0.1f, h * 0.82f),
                radius = w * 0.7f
            )

            // Tactical micro grid
            val step = 34.dp.toPx()
            val gridColor = CyberOrange.copy(alpha = 0.055f)
            var x = 0f
            while (x <= w) {
                drawLine(
                    color = gridColor,
                    start = Offset(x, 0f),
                    end = Offset(x, h),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y <= h) {
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f
                )
                y += step
            }

            // Moving cyber scanline
            val scanY = scanProgress * h
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        NeonAmber.copy(alpha = 0.06f),
                        ElectricYellow.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    startY = scanY - 40f,
                    endY = scanY + 40f
                ),
                topLeft = Offset(0f, scanY - 40f),
                size = Size(w, 80f)
            )
        }

        content()
    }
}

/**
 * Circular glowing HUD telemetry gauge with orange-to-yellow gradient arc.
 */
@Composable
fun CyberArcGauge(
    label: String,
    valueText: String,
    unitText: String,
    progress: Float,
    modifier: Modifier = Modifier,
    diameter: Dp = 84.dp,
    accentColor: Color = CyberOrange,
    secondaryColor: Color = ElectricYellow
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 6.dp.toPx()
            val inset = strokePx / 2f + 2f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)

            // Track arc
            drawArc(
                color = CyberCardBorder.copy(alpha = 0.7f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Outer faint glow arc
            drawArc(
                color = accentColor.copy(alpha = 0.25f),
                startAngle = 135f,
                sweepAngle = 270f * clamped,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round)
            )

            // Main gradient arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accentColor, NeonAmber, secondaryColor, accentColor)
                ),
                startAngle = 135f,
                sweepAngle = 270f * clamped,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.headlineSmall.copy(fontSize = 15.sp),
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            if (unitText.isNotEmpty()) {
                Text(
                    text = unitText,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = secondaryColor,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = TextMuted,
                maxLines = 1
            )
        }
    }
}
