package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OptimizationModuleId
import com.example.ui.theme.CyberCard
import com.example.ui.theme.CyberCardActive
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberOrange
import com.example.ui.theme.ElectricYellow
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun OptimizationModuleCard(
    module: OptimizationModuleId,
    icon: ImageVector,
    liveMetricLabel: String,
    isEnabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isEnabled) CyberCardActive else CyberCard,
        animationSpec = tween(220),
        label = "mod_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isEnabled) CyberOrange else CyberCardBorder,
        animationSpec = tween(220),
        label = "mod_border"
    )

    val cardShape = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("module_card_${module.name.lowercase()}")
            .clip(cardShape)
            .clickable(onClick = onToggle),
        shape = cardShape,
        color = bgColor,
        border = BorderStroke(if (isEnabled) 1.4.dp else 1.dp, borderColor),
        tonalElevation = if (isEnabled) 4.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (isEnabled) {
                        Brush.horizontalGradient(
                            colors = listOf(
                                CyberOrange.copy(alpha = 0.14f),
                                Color.Transparent,
                                ElectricYellow.copy(alpha = 0.08f)
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, Color.Transparent)
                        )
                    }
                )
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Glowing icon housing
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp))
                    .background(
                        if (isEnabled) {
                            Brush.linearGradient(listOf(CyberOrange, ElectricYellow))
                        } else {
                            Brush.linearGradient(listOf(Color(0xFF281C11), Color(0xFF1A120A)))
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = module.title,
                    tint = if (isEnabled) VoidBlack else NeonAmber,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = module.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isEnabled) ElectricYellow else TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = if (isEnabled) CyberOrange.copy(alpha = 0.25f) else Color(0xFF261A10),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (isEnabled) "ON" else "OFF",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isEnabled) ElectricYellow else TextMuted,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = module.subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = liveMetricLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isEnabled) NeonAmber else TextMuted,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            DotRadioToggle(
                checked = isEnabled,
                onCheckedChange = onToggle,
                contentDescriptionText = "${module.title} ${if (isEnabled) "ligada" else "desligada"}",
                testTag = "toggle_dot_${module.name.lowercase()}"
            )
        }
    }
}
