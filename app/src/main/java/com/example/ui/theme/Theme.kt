package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BroadcastRetroColorScheme = darkColorScheme(
  primary = BroadcastAmber,
  onPrimary = InkDark,
  primaryContainer = ColorTokens.AmberContainer,
  onPrimaryContainer = InkLight,
  secondary = BroadcastTeal,
  onSecondary = InkLight,
  secondaryContainer = StudioPanel,
  onSecondaryContainer = InkLight,
  tertiary = CrtPhosphorGreen,
  onTertiary = InkDark,
  background = StudioNavy,
  onBackground = InkLight,
  surface = StudioSlate,
  onSurface = InkLight,
  surfaceVariant = StudioPanel,
  onSurfaceVariant = RetroBeige,
  error = NewsCrimson,
  onError = InkLight,
  outline = RetroBeigeDark,
)

private val HighContrastRetroColorScheme = darkColorScheme(
  primary = HcYellow,
  onPrimary = HcBlack,
  primaryContainer = HcSurface,
  onPrimaryContainer = HcYellow,
  secondary = HcCyan,
  onSecondary = HcBlack,
  secondaryContainer = HcSurface,
  onSecondaryContainer = HcCyan,
  tertiary = HcGreen,
  onTertiary = HcBlack,
  background = HcBlack,
  onBackground = HcWhite,
  surface = HcSurface,
  onSurface = HcWhite,
  surfaceVariant = HcSurface,
  onSurfaceVariant = HcYellow,
  error = HcRed,
  onError = HcBlack,
  outline = HcWhite,
)

private object ColorTokens {
  val AmberContainer = androidx.compose.ui.graphics.Color(0xFF42310E)
}

@Composable
fun PrimeTimeTheme(
  highContrast: Boolean = false,
  textScale: Float = 1.0f,
  content: @Composable () -> Unit,
) {
  val colors = if (highContrast) HighContrastRetroColorScheme else BroadcastRetroColorScheme
  MaterialTheme(
    colorScheme = colors,
    typography = buildAppTypography(textScale),
    content = content,
  )
}
