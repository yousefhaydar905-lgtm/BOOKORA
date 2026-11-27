package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BookoraDarkColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = MidnightNavy,
    primaryContainer = SoftGoldTint,
    onPrimaryContainer = ChampagneGold,
    secondary = WarmGold,
    onSecondary = MidnightNavy,
    secondaryContainer = ElevatedNavy,
    onSecondaryContainer = IvoryText,
    tertiary = EmeraldSuccess,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = IvoryText,
    surface = DeepRoyalNavy,
    onSurface = IvoryText,
    surfaceVariant = CardNavy,
    onSurfaceVariant = SoftSilverText,
    surfaceContainerLowest = MidnightNavy,
    surfaceContainerLow = DeepRoyalNavy,
    surfaceContainer = ElevatedNavy,
    surfaceContainerHigh = CardNavy,
    surfaceContainerHighest = SlateBorderNavy,
    outline = SlateBorderNavy,
    outlineVariant = Color(0xFF1F2E5A),
    error = CrimsonDanger,
    onError = Color.White
)

private val BookoraLightColorScheme = lightColorScheme(
    primary = DeepNavyInk,
    onPrimary = WarmGold,
    primaryContainer = Color(0xFFE7DFC8),
    onPrimaryContainer = DeepNavyInk,
    secondary = BronzeGold,
    onSecondary = Color.White,
    secondaryContainer = WarmIvoryCard,
    onSecondaryContainer = DeepNavyInk,
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    background = WarmIvoryBg,
    onBackground = DeepNavyInk,
    surface = WarmIvorySurface,
    onSurface = DeepNavyInk,
    surfaceVariant = WarmIvoryCard,
    onSurfaceVariant = SecondaryInk,
    outline = Color(0xFFD4CCB8),
    outlineVariant = Color(0xFFE8E2D2),
    error = CrimsonDanger,
    onError = Color.White
)

val BookoraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BookoraTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BookoraDarkColorScheme else BookoraLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BookoraTypography,
        shapes = BookoraShapes,
        content = content
    )
}
