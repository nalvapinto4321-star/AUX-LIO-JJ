package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorOutlineSubtle = androidx.compose.ui.graphics.Color(0xFF2B1D0F)

private val AuxilioDarkColorScheme = darkColorScheme(
    primary = CyberOrange,
    onPrimary = VoidBlack,
    primaryContainer = CyberCardActive,
    onPrimaryContainer = ElectricYellow,
    secondary = ElectricYellow,
    onSecondary = VoidBlack,
    secondaryContainer = CyberCard,
    onSecondaryContainer = NeonAmber,
    tertiary = NeonAmber,
    onTertiary = VoidBlack,
    background = VoidBlack,
    onBackground = TextPrimary,
    surface = DeepObsidian,
    onSurface = TextPrimary,
    surfaceVariant = CyberCard,
    onSurfaceVariant = TextSecondary,
    outline = CyberCardBorder,
    outlineVariant = ColorOutlineSubtle,
    error = AlertCrimson,
    onError = TextPrimary
)

val CyberShapes = Shapes(
    small = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
    medium = CutCornerShape(topStart = 14.dp, bottomEnd = 14.dp),
    large = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp)
)

@Composable
fun AuxilioJJTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AuxilioDarkColorScheme,
        typography = AppTypography,
        shapes = CyberShapes,
        content = content
    )
}
