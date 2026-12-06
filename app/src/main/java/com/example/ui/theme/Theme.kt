package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SanctuaryColors(
  val goldAccent: Color,
  val goldContainer: Color,
  val onGoldContainer: Color,
  val fridayRowTint: Color,
  val heroBackground: Color,
  val heroText: Color,
  val heroMutedText: Color,
  val heroGold: Color,
)

private val LightSanctuaryColors =
  SanctuaryColors(
    goldAccent = BrassSecondary,
    goldContainer = BrassContainer,
    onGoldContainer = OnBrassContainer,
    fridayRowTint = FridayTintLight,
    heroBackground = HeroDeepEmerald,
    heroText = HeroIvoryText,
    heroMutedText = HeroMutedText,
    heroGold = HeroGoldAccent,
  )

private val DarkSanctuaryColors =
  SanctuaryColors(
    goldAccent = CrescentGold,
    goldContainer = CrescentGoldContainer,
    onGoldContainer = OnCrescentGoldContainer,
    fridayRowTint = FridayTintDark,
    heroBackground = HeroDeepEmerald,
    heroText = HeroIvoryText,
    heroMutedText = HeroMutedText,
    heroGold = HeroGoldAccent,
  )

val LocalSanctuaryColors = staticCompositionLocalOf { LightSanctuaryColors }

private val DarkColorScheme =
  darkColorScheme(
    primary = MidnightPrimary,
    onPrimary = OnMidnightPrimary,
    primaryContainer = MidnightContainer,
    onPrimaryContainer = OnMidnightContainer,
    secondary = CrescentGold,
    onSecondary = OnCrescentGold,
    secondaryContainer = CrescentGoldContainer,
    onSecondaryContainer = OnCrescentGoldContainer,
    tertiary = CelestialBlue,
    onTertiary = OnCelestialBlue,
    background = MidnightBackground,
    onBackground = IvoryOnBackground,
    surface = MidnightSurface,
    onSurface = IvoryOnBackground,
    surfaceVariant = MidnightSurfaceVariant,
    onSurfaceVariant = CeladonOnSurfaceVariant,
    surfaceContainerLow = SurfaceContainerLowDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerHigh = SurfaceContainerHighDark,
    outline = DeepTealOutline,
    outlineVariant = DeepTealOutlineVariant,
    error = ErrorRedDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = BrassSecondary,
    onSecondary = OnBrassSecondary,
    secondaryContainer = BrassContainer,
    onSecondaryContainer = OnBrassContainer,
    tertiary = HorizonTertiary,
    onTertiary = OnHorizonTertiary,
    tertiaryContainer = HorizonContainer,
    onTertiaryContainer = OnHorizonContainer,
    background = AlabasterBackground,
    onBackground = InkOnBackground,
    surface = WarmSurface,
    onSurface = InkOnBackground,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedSageOnSurfaceVariant,
    surfaceContainerLow = SurfaceContainerLowLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerHigh = SurfaceContainerHighLight,
    outline = SoftStoneOutline,
    outlineVariant = SubtleOutlineVariant,
    error = ErrorRedLight,
  )

@Composable
fun MawaqitTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  val sanctuaryColors = if (darkTheme) DarkSanctuaryColors else LightSanctuaryColors

  CompositionLocalProvider(LocalSanctuaryColors provides sanctuaryColors) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = MawaqitTypography,
      content = content,
    )
  }
}
