package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CrazyClubColorScheme = darkColorScheme(
    primary = LuxuryGold,
    onPrimary = OnGold,
    primaryContainer = GoldContainer,
    onPrimaryContainer = BrightGold,
    secondary = BrightGold,
    onSecondary = OnGold,
    secondaryContainer = HighestCard,
    onSecondaryContainer = CrispIvory,
    tertiary = EmeraldActive,
    onTertiary = MatteBlack,
    background = MatteBlack,
    onBackground = CrispIvory,
    surface = ObsidianSurface,
    onSurface = CrispIvory,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = WarmSilver,
    surfaceContainerLowest = MatteBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ElevatedCard,
    surfaceContainerHigh = HighestCard,
    surfaceContainerHighest = SubtleBorder,
    outline = SubtleBorder,
    outlineVariant = ElevatedCard,
    error = CrimsonAlert,
    onError = MatteBlack,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert,
)

private val CrazyClubShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CrazyClubTheme(
    isMarathi: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CrazyClubColorScheme,
        typography = crazyClubTypography(isMarathi = isMarathi),
        shapes = CrazyClubShapes,
        content = content
    )
}
