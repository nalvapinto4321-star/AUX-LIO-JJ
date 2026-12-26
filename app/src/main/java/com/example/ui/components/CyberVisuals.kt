package com.example.ui.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
 * Lightweight cyber-hacker background optimized for weak/low-end phones.
 * Uses drawWithCache so gradients and tactical grid lines are computed once
 * instead of redrawing continuously every frame (zero idle CPU/GPU drain).
 */
@Composable
fun CyberHudBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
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
            .drawWithCache {
                val w = size.width
                val h = size.height

                val topGlowCenter = Offset(w * 0.9f, h * 0.08f)
                val topGlowRadius = w * 0.85f
                val topGlowBrush = Brush.radialGradient(
                    colors = listOf(
                        CyberOrange.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = topGlowCenter,
                    radius = topGlowRadius
                )

                val bottomGlowCenter = Offset(w * 0.1f, h * 0.82f)
                val bottomGlowRadius = w * 0.7f
                val bottomGlowBrush = Brush.radialGradient(
                    colors = listOf(
                        ElectricYellow.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    center = bottomGlowCenter,
                    radius = bottomGlowRadius
                )

                val step = 42.dp.toPx()
                val gridColor = CyberOrange.copy(alpha = 0.05f)

                val horizonLineY = h * 0.24f
                val horizonBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        NeonAmber.copy(alpha = 0.18f),
                        ElectricYellow.copy(alpha = 0.22f),
                        Color.Transparent
                    )
                )

                onDrawBehind {
                    drawCircle(brush = topGlowBrush, center = topGlowCenter, radius = topGlowRadius)
                    drawCircle(brush = bottomGlowBrush, center = bottomGlowCenter, radius = bottomGlowRadius)

                    var x = 0f
                    while (x <= w) {
                        drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                        x += step
                    }
                    var y = 0f
                    while (y <= h) {
                        drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                        y += step
                    }

                    // Crisp static cyber accent line
                    drawLine(horizonBrush, Offset(0f, horizonLineY), Offset(w, horizonLineY), strokeWidth = 1.2f)
                }
            }
    ) {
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

            // Subtle glow arc
            drawArc(
                color = accentColor.copy(alpha = 0.22f),
                startAngle = 135f,
                sweepAngle = 270f * clamped,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx * 1.75f, cap = StrokeCap.Round)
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
