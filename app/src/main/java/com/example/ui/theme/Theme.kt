package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalCategoryPalette = staticCompositionLocalOf { LightCategoryPalette }

private val StudioLightColorScheme = lightColorScheme(
    primary = DeckIndigoLight,
    onPrimary = Color.White,
    primaryContainer = DeckIndigoLightContainer,
    onPrimaryContainer = DeckIndigoLightOnContainer,
    secondary = Color(0xFFE11D48),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE4E8),
    onSecondaryContainer = Color(0xFF6B0F26),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFDBEAFE),
    onTertiaryContainer = Color(0xFF132D6B),
    background = StudioLightBackground,
    onBackground = StudioLightOnBackground,
    surface = StudioLightSurface,
    onSurface = StudioLightOnBackground,
    surfaceVariant = StudioLightSurfaceVariant,
    onSurfaceVariant = StudioLightOnSurfaceVariant,
    surfaceContainerHigh = StudioLightSurfaceHigh,
    outline = StudioLightOutline,
    outlineVariant = StudioLightOutlineVariant,
    error = RecordCrimsonLight,
    onError = Color.White,
    errorContainer = RecordCrimsonLightContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val StudioDarkColorScheme = darkColorScheme(
    primary = DeckIndigoDark,
    onPrimary = Color(0xFF11121A),
    primaryContainer = DeckIndigoDarkContainer,
    onPrimaryContainer = DeckIndigoDarkOnContainer,
    secondary = Color(0xFFFB7185),
    onSecondary = Color(0xFF2A0C16),
    secondaryContainer = Color(0xFF421827),
    onSecondaryContainer = Color(0xFFFFDCE2),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0C1A33),
    tertiaryContainer = Color(0xFF172B4D),
    onTertiaryContainer = Color(0xFFDBEAFE),
    background = StudioDarkBackground,
    onBackground = StudioDarkOnBackground,
    surface = StudioDarkSurface,
    onSurface = StudioDarkOnBackground,
    surfaceVariant = StudioDarkSurfaceVariant,
    onSurfaceVariant = StudioDarkOnSurfaceVariant,
    surfaceContainerHigh = StudioDarkSurfaceHigh,
    outline = StudioDarkOutline,
    outlineVariant = StudioDarkOutlineVariant,
    error = RecordCrimsonDark,
    onError = Color(0xFF2C090D),
    errorContainer = RecordCrimsonDarkContainer,
    onErrorContainer = Color(0xFFFEE2E2)
)

@Composable
fun BWordSoundboardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) StudioDarkColorScheme else StudioLightColorScheme
    val categoryPalette = if (darkTheme) DarkCategoryPalette else LightCategoryPalette

    CompositionLocalProvider(LocalCategoryPalette provides categoryPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
