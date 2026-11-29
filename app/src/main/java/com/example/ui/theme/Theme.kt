package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DinuDarkColorScheme = darkColorScheme(
    primary = CobaltAccent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = EmeraldRank,
    onSecondary = Color(0xFF022C22),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = GoldShield,
    onTertiary = Color(0xFF271700),
    tertiaryContainer = Color(0xFF451A03),
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = DinuCrimson,
    onError = Color.White,
    background = ObsidianBg,
    onBackground = Color(0xFFF1F5F9),
    surface = ObsidianSurface,
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = ObsidianOutline
)

private val DinuLightColorScheme = lightColorScheme(
    primary = Color(0xFF1D4ED8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    error = DinuCrimsonDark,
    onError = Color.White,
    background = ClinicalBg,
    onBackground = Color(0xFF0F172A),
    surface = ClinicalSurface,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = ClinicalSurfaceAlt,
    onSurfaceVariant = Color(0xFF475569),
    outline = ClinicalOutline
)

private val DinuWarmReaderScheme = lightColorScheme(
    primary = Color(0xFF9A3412),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFEDD5),
    onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFF047857),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    error = DinuCrimsonDark,
    onError = Color.White,
    background = WarmReaderBg,
    onBackground = Color(0xFF292524),
    surface = WarmReaderSurface,
    onSurface = Color(0xFF292524),
    surfaceVariant = Color(0xFFEDE4D3),
    onSurfaceVariant = Color(0xFF57534E),
    outline = Color(0xFFD6CBB8)
)

@Composable
fun DinuNeetTheme(
    darkTheme: Boolean = true,
    warmReaderMode: Boolean = false,
    fontScaleMultiplier: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        warmReaderMode -> DinuWarmReaderScheme
        darkTheme -> DinuDarkColorScheme
        else -> DinuLightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildDinuTypography(fontScaleMultiplier),
        content = content
    )
}
