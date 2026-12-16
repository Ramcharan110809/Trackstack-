package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

data class TrackStackExtraColors(
    val isDark: Boolean,
    val glassSurface: Color,
    val glassBorder: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val positive: Color,
    val warning: Color,
    val danger: Color,
    val subtleText: Color,
)

val LocalTrackStackColors = staticCompositionLocalOf {
    TrackStackExtraColors(
        isDark = true,
        glassSurface = NavyCard.copy(alpha = 0.78f),
        glassBorder = NavyOutline.copy(alpha = 0.75f),
        glowPrimary = ElectricBlue,
        glowSecondary = ElectricPurple,
        positive = EmeraldMint,
        warning = AmberGold,
        danger = CoralRed,
        subtleText = InkMutedDark,
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1D356B),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = ElectricPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF341E6B),
    onSecondaryContainer = Color(0xFFE9DDFF),
    tertiary = CyanGlow,
    onTertiary = NavyVoid,
    background = NavyVoid,
    onBackground = InkLight,
    surface = NavySurface,
    onSurface = InkLight,
    surfaceVariant = NavyCard,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = NavyCardElevated,
    outline = NavyOutline,
    outlineVariant = NavyOutline.copy(alpha = 0.45f),
    error = CoralRed,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Color(0xFF0E2A66),
    secondary = ElectricPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE4FF),
    onSecondaryContainer = Color(0xFF2D1268),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color.White,
    background = SlateCanvas,
    onBackground = InkDark,
    surface = PureWhite,
    onSurface = InkDark,
    surfaceVariant = IceSurface,
    onSurfaceVariant = InkMutedLight,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = SlateCanvas,
    surfaceContainer = PureWhite,
    surfaceContainerHigh = IceSurface,
    outline = SlateBorder,
    outlineVariant = SlateBorder.copy(alpha = 0.6f),
    error = CoralRed,
    onError = Color.White,
)

val TrackStackShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun TrackStackTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) {
        TrackStackExtraColors(
            isDark = true,
            glassSurface = NavyCard.copy(alpha = 0.82f),
            glassBorder = ElectricBlue.copy(alpha = 0.24f),
            glowPrimary = ElectricBlue,
            glowSecondary = ElectricPurple,
            positive = EmeraldMint,
            warning = AmberGold,
            danger = CoralRed,
            subtleText = InkMutedDark,
        )
    } else {
        TrackStackExtraColors(
            isDark = false,
            glassSurface = PureWhite.copy(alpha = 0.92f),
            glassBorder = SlateBorder,
            glowPrimary = ElectricBlue,
            glowSecondary = ElectricPurple,
            positive = EmeraldMint,
            warning = AmberGold,
            danger = CoralRed,
            subtleText = InkMutedLight,
        )
    }

    CompositionLocalProvider(LocalTrackStackColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TrackStackTypography,
            shapes = TrackStackShapes,
            content = content
        )
    }
}
