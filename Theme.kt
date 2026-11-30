package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LoopDarkColorScheme = darkColorScheme(
  primary = LoopOrange,
  onPrimary = LoopWhite,
  primaryContainer = LoopOrangeContainer,
  onPrimaryContainer = LoopOrangeBright,
  secondary = LoopGold,
  onSecondary = LoopNavyDeep,
  secondaryContainer = LoopNavyElevated,
  onSecondaryContainer = LoopWhite,
  tertiary = LoopEmerald,
  onTertiary = LoopNavyDeep,
  background = LoopNavy,
  onBackground = LoopWhite,
  surface = LoopNavySurface,
  onSurface = LoopWhite,
  surfaceVariant = LoopNavyElevated,
  onSurfaceVariant = LoopMutedText,
  outline = LoopNavyBorder,
  error = LoopCrimson,
  onError = LoopWhite,
)

private val LoopLightColorScheme = lightColorScheme(
  primary = LoopOrange,
  onPrimary = LoopWhite,
  primaryContainer = LoopLightOrangeContainer,
  onPrimaryContainer = LoopNavy,
  secondary = LoopGold,
  onSecondary = LoopNavy,
  secondaryContainer = LoopLightElevated,
  onSecondaryContainer = LoopNavy,
  tertiary = LoopEmerald,
  onTertiary = LoopWhite,
  background = LoopLightBg,
  onBackground = LoopNavy,
  surface = LoopLightSurface,
  onSurface = LoopNavy,
  surfaceVariant = LoopLightElevated,
  onSurfaceVariant = LoopLightMutedText,
  outline = LoopLightBorder,
  error = LoopCrimson,
  onError = LoopWhite,
)

private val LoopShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(24.dp),
)

@Composable
fun LoopIndiaTheme(
  themeMode: String = "dark",
  content: @Composable () -> Unit,
) {
  val useDark = when (themeMode) {
    "light" -> false
    "system" -> isSystemInDarkTheme()
    else -> true
  }
  MaterialTheme(
    colorScheme = if (useDark) LoopDarkColorScheme else LoopLightColorScheme,
    typography = LoopTypography,
    shapes = LoopShapes,
    content = content,
  )
}
