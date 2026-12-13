package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AladeenDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBlack,
    primaryContainer = ElectricBlue,
    onPrimaryContainer = PureWhite,
    secondary = CosmicPurple,
    onSecondary = PureWhite,
    secondaryContainer = DeepViolet,
    onSecondaryContainer = PureWhite,
    tertiary = RoyalGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = DeepSpaceNavy,
    onSurface = PureWhite,
    surfaceVariant = GlassSurface,
    onSurfaceVariant = MutedSilver,
    outline = SubtleBorder,
    error = CrimsonGlow,
    onError = PureWhite
)

private val AladeenShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AladeenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AladeenDarkColorScheme,
        typography = AladeenTypography,
        shapes = AladeenShapes,
        content = content
    )
}
