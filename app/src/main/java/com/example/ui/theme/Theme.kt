package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val EmeraldWildsColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF032315),
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = ParchmentLight,
    secondary = AntiqueGold,
    onSecondary = MahoganyDark,
    secondaryContainer = MahoganyMid,
    onSecondaryContainer = BrightGold,
    tertiary = SapphireWild,
    onTertiary = Color.White,
    tertiaryContainer = SapphireDeep,
    onTertiaryContainer = Color(0xFFD6EEFF),
    background = DeepCanopyNight,
    onBackground = ParchmentLight,
    surface = MahoganyDark,
    onSurface = ParchmentLight,
    surfaceVariant = MahoganyMid,
    onSurfaceVariant = ParchmentMid,
    outline = CarvedBronze,
    outlineVariant = MahoganyLight,
    error = RubyHazard,
    onError = Color.White,
    errorContainer = RubyDeep,
    onErrorContainer = Color(0xFFFFDAD6)
)

private val EmeraldShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun EmeraldWildsTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = EmeraldWildsColorScheme,
        typography = Typography,
        shapes = EmeraldShapes,
        content = content
    )
}
