package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RoleFrameColorScheme = darkColorScheme(
    primary = ChampagneGold,
    onPrimary = Color(0xFF1A1409),
    primaryContainer = ChampagneGoldContainer,
    onPrimaryContainer = ChampagneGoldBright,
    secondary = WarmTerracotta,
    onSecondary = Color(0xFF1D100A),
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = Color(0xFFF6C6AD),
    tertiary = EmeraldSuccess,
    onTertiary = Color(0xFF0A1D13),
    background = ObsidianBackground,
    onBackground = IvoryText,
    surface = StudioSurface,
    onSurface = IvoryText,
    surfaceVariant = StudioSurfaceHigh,
    onSurfaceVariant = MutedStone,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = StudioSurface,
    surfaceContainer = StudioSurfaceHigh,
    surfaceContainerHigh = StudioSurfaceHighest,
    outline = SubtleHairline,
    outlineVariant = Color(0xFF242830),
    error = SoftCrimson,
    onError = Color(0xFF2A0F11),
    errorContainer = SoftCrimsonContainer,
    onErrorContainer = Color(0xFFF7C5C5),
)

private val RoleFrameShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RoleFrameTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RoleFrameColorScheme,
        typography = Typography,
        shapes = RoleFrameShapes,
        content = content
    )
}
