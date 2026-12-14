package com.girish.hisaab.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalType = staticCompositionLocalOf { HisaabType() }
private val LocalSpacing = staticCompositionLocalOf { HisaabSpacing() }
private val LocalShapes = staticCompositionLocalOf { HisaabShapes() }

object HisaabTheme {
    val colors: HisaabColors
        @Composable get() = LocalColors.current
    val type: HisaabType
        @Composable get() = LocalType.current
    val spacing: HisaabSpacing
        @Composable get() = LocalSpacing.current
    val shapes: HisaabShapes
        @Composable get() = LocalShapes.current
}

/** Wallpaper colours stay off on purpose, so the app looks the same on every brand (SPEC §8.2). */
@Composable
fun HisaabTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (darkTheme) DarkColors else LightColors
    val type = HisaabType()
    CompositionLocalProvider(LocalColors provides colors, LocalType provides type) {
        MaterialTheme(colorScheme = colors.toMaterial(), typography = type.toMaterial(), content = content)
    }
}

/** Material widgets (pickers, switches, sheets) use the same tokens. */
private fun HisaabColors.toMaterial() = (if (isDark) darkColorScheme() else lightColorScheme()).copy(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = outline,
    onPrimaryContainer = textPrimary,
    secondary = accent,
    secondaryContainer = outline,
    onSecondaryContainer = textPrimary,
    tertiaryContainer = outline,
    onTertiaryContainer = textPrimary,
    background = background,
    onBackground = textPrimary,
    surface = background,
    onSurface = textPrimary,
    surfaceVariant = outline,
    onSurfaceVariant = textSecondary,
    surfaceContainerLowest = surface,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface,
    surfaceContainerHighest = outline,
    outline = textSecondary,
    outlineVariant = outline,
    error = danger,
)

private fun HisaabType.toMaterial() = Typography(
    headlineLarge = hero,
    titleLarge = title,
    titleMedium = bodyStrong,
    bodyLarge = body,
    bodyMedium = body,
    bodySmall = caption,
    labelLarge = label,
    labelMedium = label,
    labelSmall = caption,
)
