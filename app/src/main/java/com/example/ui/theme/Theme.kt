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
    primary = LogoCoralSoft,
    onPrimary = Color(0xFF2B120C),
    primaryContainer = BrandContainerDark,
    onPrimaryContainer = Color(0xFFFFDBD3),
    secondary = LogoSageTeal,
    onSecondary = Color(0xFF0A2423),
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = LogoMintTint,
    tertiary = LogoArrowBlueDark,
    onTertiary = Color(0xFF072330),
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
    primary = LogoCoralDeep,
    onPrimary = Color.White,
    primaryContainer = BrandContainerLight,
    onPrimaryContainer = Color(0xFF5D1D12),
    secondary = LogoSageDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3F1F0),
    onSecondaryContainer = Color(0xFF1A3F3D),
    tertiary = LogoArrowBlue,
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
  val view = androidx.compose.ui.platform.LocalView.current
  if (!view.isInEditMode) {
    androidx.compose.runtime.SideEffect {
      val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
      val controller = androidx.core.view.WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !darkTheme
      controller.isAppearanceLightNavigationBars = !darkTheme
    }
  }
  MaterialTheme(
    colorScheme = colorScheme,
    typography = AppTypography,
    shapes = AppShapes,
    content = content,
  )
}
