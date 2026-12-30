package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SlugFuryDarkScheme = darkColorScheme(
  primary = ArcadeGold,
  onPrimary = ArcadeNightBg,
  primaryContainer = ArcadeSteelPanel,
  onPrimaryContainer = ArcadeGold,
  secondary = ArcadeOrange,
  onSecondary = ArcadeNightBg,
  secondaryContainer = ArcadeGunmetal,
  onSecondaryContainer = ArcadeOrange,
  tertiary = ArcadeCyan,
  onTertiary = ArcadeNightBg,
  background = ArcadeNightBg,
  onBackground = ArcadeOffWhite,
  surface = ArcadeGunmetal,
  onSurface = ArcadeOffWhite,
  surfaceVariant = ArcadeSteelPanel,
  onSurfaceVariant = ArcadeMutedSlate,
  error = ArcadeCrimson,
  onError = ArcadeOffWhite,
)

/**
 * Top-level Material 3 theme tailored for Slug Fury's dark Neo-Geo arcade aesthetic.
 */
@Composable
fun SlugFuryTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = SlugFuryDarkScheme,
    typography = SlugFuryTypography,
    content = content,
  )
}
