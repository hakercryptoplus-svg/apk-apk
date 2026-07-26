package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
  primary = IslamicEmerald,
  onPrimary = SurfaceWhite,
  primaryContainer = EmeraldContainer,
  onPrimaryContainer = OnEmeraldContainer,
  secondary = EmeraldLight,
  onSecondary = SurfaceWhite,
  secondaryContainer = EmeraldContainer,
  onSecondaryContainer = OnEmeraldContainer,
  background = WarmSandBackground,
  onBackground = TextDark,
  surface = SurfaceWhite,
  onSurface = TextDark,
  tertiary = AccentGold
)

private val DarkColorScheme = darkColorScheme(
  primary = EmeraldLight,
  onPrimary = SurfaceWhite,
  primaryContainer = OnEmeraldContainer,
  onPrimaryContainer = EmeraldContainer,
  secondary = IslamicEmerald,
  onSecondary = SurfaceWhite,
  background = Color(0xFF121B13),
  onBackground = WarmSandBackground,
  surface = Color(0xFF1B261D),
  onSurface = WarmSandBackground
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    content = content
  )
}
