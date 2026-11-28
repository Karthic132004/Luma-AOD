package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LumaDarkColorScheme = darkColorScheme(
    primary = LumaCyan,
    onPrimary = OnLumaCyan,
    primaryContainer = LumaCyanContainer,
    onPrimaryContainer = LumaIce,
    secondary = ShieldEmerald,
    onSecondary = PureOledBlack,
    secondaryContainer = ShieldEmeraldContainer,
    onSecondaryContainer = LumaSilver,
    tertiary = ThermalAmber,
    onTertiary = PureOledBlack,
    tertiaryContainer = ThermalAmberContainer,
    onTertiaryContainer = ThermalAmber,
    error = ThermalCrimson,
    onError = PureOledBlack,
    errorContainer = ThermalCrimsonContainer,
    onErrorContainer = ThermalCrimson,
    background = ObsidianBg,
    onBackground = LumaSilver,
    surface = ObsidianSurface,
    onSurface = LumaSilver,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = LumaMuted,
    surfaceContainerLowest = PureOledBlack,
    surfaceContainerLow = ObsidianBg,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceElevated,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = HairlineBorder,
    outlineVariant = HairlineBorderSubtle
)

val LumaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun LumaAodTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LumaDarkColorScheme,
        typography = LumaTypography,
        shapes = LumaShapes,
        content = content
    )
}
