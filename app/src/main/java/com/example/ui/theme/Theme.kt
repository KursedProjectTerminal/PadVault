package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode

val LocalAppThemeMode = staticCompositionLocalOf { AppThemeMode.DARK }

private val DarkPalette =
  darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkBg,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkPrimary,
    secondary = DarkSecondary,
    onSecondary = DarkBg,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkSecondary,
    tertiary = DarkTertiary,
    onTertiary = DarkBg,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkTextPrimary,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkBg,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceHigh,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = StatusFail,
    onError = DarkTextPrimary,
  )

private val LightPalette =
  lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightSurface,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightPrimary,
    secondary = LightSecondary,
    onSecondary = LightSurface,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightSecondary,
    tertiary = LightTertiary,
    onTertiary = LightSurface,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightTertiary,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = StatusFail,
    onError = LightSurface,
  )

private val DuckDetectivePalette =
  darkColorScheme(
    primary = DuckPrimary,
    onPrimary = DuckBg,
    primaryContainer = DuckPrimaryContainer,
    onPrimaryContainer = DuckPrimary,
    secondary = DuckSecondary,
    onSecondary = DuckBg,
    secondaryContainer = DuckSecondaryContainer,
    onSecondaryContainer = DuckSecondary,
    tertiary = DuckTertiary,
    onTertiary = DuckBg,
    tertiaryContainer = DuckTertiaryContainer,
    onTertiaryContainer = DuckTextPrimary,
    background = DuckBg,
    onBackground = DuckTextPrimary,
    surface = DuckSurface,
    onSurface = DuckTextPrimary,
    surfaceVariant = DuckSurfaceVariant,
    onSurfaceVariant = DuckTextSecondary,
    surfaceContainerLowest = DuckBg,
    surfaceContainerLow = DuckSurface,
    surfaceContainer = DuckSurfaceVariant,
    surfaceContainerHigh = DuckSurfaceHigh,
    outline = DuckOutline,
    outlineVariant = DuckOutline,
    error = StatusFail,
    onError = DuckTextPrimary,
  )

private val PinkPurpleFlowerPalette =
  darkColorScheme(
    primary = FlowerPrimary,
    onPrimary = FlowerBg,
    primaryContainer = FlowerPrimaryContainer,
    onPrimaryContainer = FlowerPrimary,
    secondary = FlowerSecondary,
    onSecondary = FlowerBg,
    secondaryContainer = FlowerSecondaryContainer,
    onSecondaryContainer = FlowerSecondary,
    tertiary = FlowerTertiary,
    onTertiary = FlowerBg,
    tertiaryContainer = FlowerTertiaryContainer,
    onTertiaryContainer = FlowerTextPrimary,
    background = FlowerBg,
    onBackground = FlowerTextPrimary,
    surface = FlowerSurface,
    onSurface = FlowerTextPrimary,
    surfaceVariant = FlowerSurfaceVariant,
    onSurfaceVariant = FlowerTextSecondary,
    surfaceContainerLowest = FlowerBg,
    surfaceContainerLow = FlowerSurface,
    surfaceContainer = FlowerSurfaceVariant,
    surfaceContainerHigh = FlowerSurfaceHigh,
    outline = FlowerOutline,
    outlineVariant = FlowerOutline,
    error = StatusFail,
    onError = FlowerTextPrimary,
  )

private val RainyFrogPalette =
  darkColorScheme(
    primary = FrogPrimary,
    onPrimary = FrogBg,
    primaryContainer = FrogPrimaryContainer,
    onPrimaryContainer = FrogPrimary,
    secondary = FrogSecondary,
    onSecondary = FrogBg,
    secondaryContainer = FrogSecondaryContainer,
    onSecondaryContainer = FrogSecondary,
    tertiary = FrogTertiary,
    onTertiary = FrogBg,
    tertiaryContainer = FrogTertiaryContainer,
    onTertiaryContainer = FrogTextPrimary,
    background = FrogBg,
    onBackground = FrogTextPrimary,
    surface = FrogSurface,
    onSurface = FrogTextPrimary,
    surfaceVariant = FrogSurfaceVariant,
    onSurfaceVariant = FrogTextSecondary,
    surfaceContainerLowest = FrogBg,
    surfaceContainerLow = FrogSurface,
    surfaceContainer = FrogSurfaceVariant,
    surfaceContainerHigh = FrogSurfaceHigh,
    outline = FrogOutline,
    outlineVariant = FrogOutline,
    error = StatusFail,
    onError = FrogTextPrimary,
  )

fun colorSchemeForTheme(mode: AppThemeMode): ColorScheme =
  when (mode) {
    AppThemeMode.DARK -> DarkPalette
    AppThemeMode.LIGHT -> LightPalette
    AppThemeMode.DUCK_DETECTIVE -> DuckDetectivePalette
    AppThemeMode.PINK_PURPLE_FLOWER -> PinkPurpleFlowerPalette
    AppThemeMode.RAINY_FROG -> RainyFrogPalette
  }

val SweetBytesShapes =
  Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
  )

@Composable
fun SweetBytesTheme(
  themeMode: AppThemeMode = AppThemeMode.DARK,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalAppThemeMode provides themeMode) {
    MaterialTheme(
      colorScheme = colorSchemeForTheme(themeMode),
      typography = SweetBytesTypography,
      shapes = SweetBytesShapes,
      content = content,
    )
  }
}
