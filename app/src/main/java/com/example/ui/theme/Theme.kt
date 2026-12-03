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

private val CozyTeaTimePalette =
  lightColorScheme(
    primary = TeaPrimary,
    onPrimary = TeaSurface,
    primaryContainer = TeaPrimaryContainer,
    onPrimaryContainer = TeaPrimary,
    secondary = TeaSecondary,
    onSecondary = TeaSurface,
    secondaryContainer = TeaSecondaryContainer,
    onSecondaryContainer = TeaSecondary,
    tertiary = TeaTertiary,
    onTertiary = TeaSurface,
    tertiaryContainer = TeaTertiaryContainer,
    onTertiaryContainer = TeaTertiary,
    background = TeaBg,
    onBackground = TeaTextPrimary,
    surface = TeaSurface,
    onSurface = TeaTextPrimary,
    surfaceVariant = TeaSurfaceVariant,
    onSurfaceVariant = TeaTextSecondary,
    surfaceContainerLowest = TeaSurface,
    surfaceContainerLow = TeaBg,
    surfaceContainer = TeaSurfaceVariant,
    surfaceContainerHigh = TeaSurfaceHigh,
    outline = TeaOutline,
    outlineVariant = TeaOutline,
    error = StatusFail,
    onError = TeaSurface,
  )

private val PixelBakeryPalette =
  darkColorScheme(
    primary = BakeryPrimary,
    onPrimary = BakeryBg,
    primaryContainer = BakeryPrimaryContainer,
    onPrimaryContainer = BakeryPrimary,
    secondary = BakerySecondary,
    onSecondary = BakeryBg,
    secondaryContainer = BakerySecondaryContainer,
    onSecondaryContainer = BakerySecondary,
    tertiary = BakeryTertiary,
    onTertiary = BakeryBg,
    tertiaryContainer = BakeryTertiaryContainer,
    onTertiaryContainer = BakeryTextPrimary,
    background = BakeryBg,
    onBackground = BakeryTextPrimary,
    surface = BakerySurface,
    onSurface = BakeryTextPrimary,
    surfaceVariant = BakerySurfaceVariant,
    onSurfaceVariant = BakeryTextSecondary,
    surfaceContainerLowest = BakeryBg,
    surfaceContainerLow = BakerySurface,
    surfaceContainer = BakerySurfaceVariant,
    surfaceContainerHigh = BakerySurfaceHigh,
    outline = BakeryOutline,
    outlineVariant = BakeryOutline,
    error = StatusFail,
    onError = BakeryTextPrimary,
  )

private val StarlightCampfirePalette =
  darkColorScheme(
    primary = CampPrimary,
    onPrimary = CampBg,
    primaryContainer = CampPrimaryContainer,
    onPrimaryContainer = CampPrimary,
    secondary = CampSecondary,
    onSecondary = CampBg,
    secondaryContainer = CampSecondaryContainer,
    onSecondaryContainer = CampSecondary,
    tertiary = CampTertiary,
    onTertiary = CampBg,
    tertiaryContainer = CampTertiaryContainer,
    onTertiaryContainer = CampTextPrimary,
    background = CampBg,
    onBackground = CampTextPrimary,
    surface = CampSurface,
    onSurface = CampTextPrimary,
    surfaceVariant = CampSurfaceVariant,
    onSurfaceVariant = CampTextSecondary,
    surfaceContainerLowest = CampBg,
    surfaceContainerLow = CampSurface,
    surfaceContainer = CampSurfaceVariant,
    surfaceContainerHigh = CampSurfaceHigh,
    outline = CampOutline,
    outlineVariant = CampOutline,
    error = StatusFail,
    onError = CampTextPrimary,
  )

private val SunnyPicnicPalette =
  lightColorScheme(
    primary = PicnicPrimary,
    onPrimary = PicnicSurface,
    primaryContainer = PicnicPrimaryContainer,
    onPrimaryContainer = PicnicPrimary,
    secondary = PicnicSecondary,
    onSecondary = PicnicSurface,
    secondaryContainer = PicnicSecondaryContainer,
    onSecondaryContainer = PicnicSecondary,
    tertiary = PicnicTertiary,
    onTertiary = PicnicSurface,
    tertiaryContainer = PicnicTertiaryContainer,
    onTertiaryContainer = PicnicTertiary,
    background = PicnicBg,
    onBackground = PicnicTextPrimary,
    surface = PicnicSurface,
    onSurface = PicnicTextPrimary,
    surfaceVariant = PicnicSurfaceVariant,
    onSurfaceVariant = PicnicTextSecondary,
    surfaceContainerLowest = PicnicSurface,
    surfaceContainerLow = PicnicBg,
    surfaceContainer = PicnicSurfaceVariant,
    surfaceContainerHigh = PicnicSurfaceHigh,
    outline = PicnicOutline,
    outlineVariant = PicnicOutline,
    error = StatusFail,
    onError = PicnicSurface,
  )

fun colorSchemeForTheme(mode: AppThemeMode): ColorScheme =
  when (mode) {
    AppThemeMode.DARK -> DarkPalette
    AppThemeMode.LIGHT -> LightPalette
    AppThemeMode.DUCK_DETECTIVE -> DuckDetectivePalette
    AppThemeMode.PINK_PURPLE_FLOWER -> PinkPurpleFlowerPalette
    AppThemeMode.RAINY_FROG -> RainyFrogPalette
    AppThemeMode.COZY_TEA_TIME -> CozyTeaTimePalette
    AppThemeMode.PIXEL_BAKERY -> PixelBakeryPalette
    AppThemeMode.STARLIGHT_CAMPFIRE -> StarlightCampfirePalette
    AppThemeMode.SUNNY_PICNIC -> SunnyPicnicPalette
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
