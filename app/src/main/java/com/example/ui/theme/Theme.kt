package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightBlueWhiteColorScheme =
  lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = IceBlueContainer,
    onPrimaryContainer = OnIceBlueContainer,
    secondary = AzureSecondary,
    onSecondary = Color.White,
    secondaryContainer = SkyTintContainer,
    onSecondaryContainer = OnSkyTintContainer,
    tertiary = CyanAccent,
    onTertiary = Color.White,
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = OnCyanContainer,
    background = GlacierBackground,
    onBackground = OnSlateInk,
    surface = PureWhiteSurface,
    onSurface = OnSlateInk,
    surfaceVariant = SoftBlueSurfaceVariant,
    onSurfaceVariant = MutedSlateInk,
    outline = BorderBlueGray,
    outlineVariant = DividerBlueGray,
    error = ErrorCrimson,
    onError = Color.White,
    errorContainer = ErrorCrimsonContainer,
    onErrorContainer = ErrorCrimson,
  )

private val DarkNavyBlueColorScheme =
  darkColorScheme(
    primary = DarkPrimaryBlue,
    onPrimary = Color(0xFF04224A),
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = IceBlueContainer,
    secondary = CobaltLight,
    onSecondary = Color.White,
    secondaryContainer = DarkNavySurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    tertiary = CyanAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF0B3B59),
    onTertiaryContainer = CyanContainer,
    background = DarkNavyBackground,
    onBackground = DarkOnSurface,
    surface = DarkNavySurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkNavySurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = Color(0xFF2B4268),
    outlineVariant = Color(0xFF1E3254),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
  )

val AmHomecareShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun AmHomecareTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkNavyBlueColorScheme else LightBlueWhiteColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AmHomecareTypography,
    shapes = AmHomecareShapes,
    content = content,
  )
}
