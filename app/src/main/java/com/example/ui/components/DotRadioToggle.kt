package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.ElectricYellow
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.SolarCore

/**
 * Custom cyber radio-dot toggle ("bolinha que quando clica fica preenchida").
 * Reserves at least 48dp x 48dp touch target for accessibility.
 * When OFF: hollow glowing orange ring.
 * When ON: filled glowing yellow-to-orange core with animated energy pulse halo.
 */
@Composable
fun DotRadioToggle(
    checked: Boolean,
    onCheckedChange: () -> Unit,
    contentDescriptionText: String,
    testTag: String,
    modifier: Modifier = Modifier,
    visualSize: Dp = 28.dp
) {
    val fillScale by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dot_fill"
    )
    val ringColor by animateColorAsState(
        targetValue = if (checked) ElectricYellow else CyberOrange.copy(alpha = 0.65f),
        animationSpec = tween(220),
        label = "ring_color"
    )

    val pulseTransition = rememberInfiniteTransition(label = "dot_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_wave"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .testTag(testTag)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = false, radius = 24.dp, color = ElectricYellow),
                role = Role.Switch,
                onClick = onCheckedChange
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(visualSize + 10.dp)) {
            val outerRadius = visualSize.toPx() / 2f
            val centerOffset = center

            if (checked) {
                // Animated expanding cyber pulse ring
                val haloRadius = outerRadius + (5.dp.toPx() * pulse)
                drawCircle(
                    color = ElectricYellow.copy(alpha = (1f - pulse) * 0.45f),
                    radius = haloRadius,
                    center = centerOffset,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                // Soft inner glow aura
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CyberOrange.copy(alpha = 0.42f),
                            Color.Transparent
                        ),
                        center = centerOffset,
                        radius = outerRadius * 1.45f
                    ),
                    radius = outerRadius * 1.45f,
                    center = centerOffset
                )
            }

            // Outer circular bezel ring
            drawCircle(
                color = ringColor,
                radius = outerRadius,
                center = centerOffset,
                style = Stroke(width = 2.4.dp.toPx())
            )

            // Inner filled glowing dot ("bolinha preenchida")
            if (fillScale > 0.02f) {
                val coreRadius = (outerRadius - 4.dp.toPx()) * fillScale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SolarCore, ElectricYellow, NeonAmber, CyberOrange),
                        center = centerOffset,
                        radius = coreRadius.coerceAtLeast(1f)
                    ),
                    radius = coreRadius,
                    center = centerOffset
                )
            } else {
                // Tiny dormant tactical dot hint at center
                drawCircle(
                    color = CyberOrange.copy(alpha = 0.18f),
                    radius = 2.5.dp.toPx(),
                    center = centerOffset
                )
            }
        }
    }
}
