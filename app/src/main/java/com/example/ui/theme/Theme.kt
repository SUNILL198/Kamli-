package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val SonaDarkColorScheme = darkColorScheme(
    primary = RoyalLavender,
    onPrimary = PitchBlack,
    primaryContainer = SoftVioletContainer,
    onPrimaryContainer = LilacGlow,
    secondary = LilacGlow,
    onSecondary = PitchBlack,
    secondaryContainer = ObsidianElevated,
    onSecondaryContainer = CrispWhite,
    tertiary = SoftRose,
    onTertiary = PitchBlack,
    background = PitchBlack,
    onBackground = CrispWhite,
    surface = ObsidianSurface,
    onSurface = CrispWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = SoftSilver,
    outline = DeepAmethyst,
    outlineVariant = ObsidianElevated,
    error = ErrorCrimson,
    onError = PitchBlack
)

private val SonaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SonaAiTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SonaDarkColorScheme,
        typography = SonaTypography,
        shapes = SonaShapes,
        content = content
    )
}
