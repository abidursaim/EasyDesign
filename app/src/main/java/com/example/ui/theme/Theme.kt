package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Crisper, less-rounded architectural studio shapes
val AppShapes =
  Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp),
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = VermilionAccent,
    onPrimary = Color.White,
    primaryContainer = VermilionContainerDark,
    onPrimaryContainer = Color(0xFFFFC9BE),
    secondary = StudioDarkText,
    onSecondary = StudioDarkSurface,
    secondaryContainer = StudioDarkSurfaceElevated,
    onSecondaryContainer = StudioDarkText,
    tertiary = ShutterAmber,
    onTertiary = Color.White,
    background = StudioDarkCanvas,
    onBackground = StudioDarkText,
    surface = StudioDarkSurface,
    onSurface = StudioDarkText,
    surfaceVariant = StudioDarkSurfaceElevated,
    onSurfaceVariant = StudioDarkMuted,
    outline = StudioDarkBorder,
    outlineVariant = StudioDarkBorder,
    error = ClearanceRed,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = VermilionAccent,
    onPrimary = Color.White,
    primaryContainer = VermilionContainerLight,
    onPrimaryContainer = Color(0xFF7A2212),
    secondary = StudioLightText,
    onSecondary = Color.White,
    secondaryContainer = StudioLightSurfaceSubtle,
    onSecondaryContainer = StudioLightText,
    tertiary = ShutterAmber,
    onTertiary = Color.White,
    background = StudioLightCanvas,
    onBackground = StudioLightText,
    surface = StudioLightSurface,
    onSurface = StudioLightText,
    surfaceVariant = StudioLightSurfaceSubtle,
    onSurfaceVariant = StudioLightMuted,
    outline = StudioLightBorder,
    outlineVariant = StudioLightBorder,
    error = ClearanceRed,
  )

@Composable
fun EasyDesignTheme(
  darkTheme: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
