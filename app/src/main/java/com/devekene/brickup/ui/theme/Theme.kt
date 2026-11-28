package com.devekene.brickup.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BrickUpLightColorScheme = lightColorScheme(
  primary = ElectricCyan,
  onPrimary = Color.White,
  primaryContainer = CyanDim,
  onPrimaryContainer = ElectricCyan,
  secondary = NeonMagenta,
  onSecondary = Color.White,
  secondaryContainer = MagentaDim,
  onSecondaryContainer = NeonMagenta,
  tertiary = SolarAmber,
  onTertiary = Color.White,
  background = Color.White,
  onBackground = TextPrimary,
  surface = DeepSlate,
  onSurface = TextPrimary,
  surfaceVariant = ElevatedNavy,
  onSurfaceVariant = TextSecondary,
  outline = CardStroke,
  error = CoralDanger,
  onError = Color.White,
)

private val BrickUpShapes = Shapes(
  small = RoundedCornerShape(8.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(20.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BrickUpTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = BrickUpLightColorScheme,
    typography = BrickUpTypography,
    shapes = BrickUpShapes,
    content = content,
  )
}
