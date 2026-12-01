package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ObsidianDarkColorScheme = darkColorScheme(
  primary = AccentSuccess,
  onPrimary = BgPrimary,
  primaryContainer = BgElevated,
  onPrimaryContainer = TextPrimary,
  secondary = AccentPurple,
  onSecondary = BgPrimary,
  secondaryContainer = BgElevated,
  onSecondaryContainer = TextPrimary,
  tertiary = AccentGold,
  onTertiary = BgPrimary,
  background = BgPrimary,
  onBackground = TextPrimary,
  surface = BgSurface,
  onSurface = TextPrimary,
  surfaceVariant = BgElevated,
  onSurfaceVariant = TextSecondary,
  outline = BorderSubtle,
  error = AccentDanger,
  onError = TextPrimary,
)

@Composable
fun ObsidianCrownTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = ObsidianDarkColorScheme,
    typography = ObsidianTypography,
    content = content,
  )
}
