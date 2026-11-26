package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NatakBoxColorScheme = darkColorScheme(
    primary = CinemaCrimson,
    onPrimary = CrispWhite,
    primaryContainer = CinemaCrimsonDark,
    onPrimaryContainer = CrispWhite,
    secondary = RoyalGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = RoyalGold,
    tertiary = ElectricTeal,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = CrispWhite,
    surface = VelvetCharcoal,
    onSurface = CrispWhite,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = MutedSilver,
    surfaceContainerLow = VelvetCharcoal,
    surfaceContainer = ElevatedSlate,
    surfaceContainerHigh = SurfaceHighlight,
    outline = HairlineOutline,
    error = RoseError,
    onError = ObsidianBlack
)

val NatakBoxShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NatakBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NatakBoxColorScheme,
        typography = NatakBoxTypography,
        shapes = NatakBoxShapes,
        content = content
    )
}
