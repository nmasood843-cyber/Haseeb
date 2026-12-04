package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkSecretColorScheme = darkColorScheme(
    primary = TarnishedBrass,
    onPrimary = ObsidianVoid,
    primaryContainer = CryptStoneElevated,
    onPrimaryContainer = CandleAmber,
    secondary = SpectralCyan,
    onSecondary = ObsidianVoid,
    secondaryContainer = CryptStone,
    onSecondaryContainer = ParchmentBone,
    tertiary = BloodPulse,
    onTertiary = ParchmentBone,
    tertiaryContainer = DriedCrimson,
    onTertiaryContainer = ParchmentBone,
    background = ObsidianVoid,
    onBackground = ParchmentBone,
    surface = MidnightAbyss,
    onSurface = ParchmentBone,
    surfaceVariant = CryptStone,
    onSurfaceVariant = AshGray,
    outline = CryptBorder,
    error = BloodPulse,
    onError = ParchmentBone
)

private val DarkSecretShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(14.dp)
)

@Composable
fun DarkSecretTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkSecretColorScheme,
        typography = DarkSecretTypography,
        shapes = DarkSecretShapes,
        content = content
    )
}
