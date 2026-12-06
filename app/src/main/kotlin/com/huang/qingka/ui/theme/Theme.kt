package com.huang.qingka.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
  primary = QingKaColors.Mint,
  onPrimary = Color.White,
  primaryContainer = QingKaColors.MintContainer,
  onPrimaryContainer = QingKaColors.MintDark,
  secondary = QingKaColors.Orange,
  onSecondary = Color.White,
  secondaryContainer = QingKaColors.OrangeContainer,
  onSecondaryContainer = Color(0xFFD97706),
  tertiary = QingKaColors.SkyBlue,
  onTertiary = Color.White,
  tertiaryContainer = QingKaColors.SkyBlueContainer,
  onTertiaryContainer = Color(0xFF1971C2),
  error = QingKaColors.Coral,
  onError = Color.White,
  errorContainer = QingKaColors.CoralContainer,
  onErrorContainer = Color(0xFFC92A2A),
  background = QingKaColors.Background,
  onBackground = QingKaColors.TextPrimary,
  surface = QingKaColors.Card,
  onSurface = QingKaColors.TextPrimary,
  surfaceVariant = QingKaColors.SurfaceSubtle,
  onSurfaceVariant = QingKaColors.TextSecondary,
  outline = QingKaColors.Divider,
  outlineVariant = QingKaColors.TrackGray,
)

@Composable
fun QingKaTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = LightColors,
    typography = QingKaTypography,
    shapes = AppShapes,
    content = content,
  )
}
