package com.girish.hisaab.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** SPEC §8.2. Colour only ever means a state: amber 80%, red over limit, green money in, accent the next action. */
@Immutable
data class HisaabColors(
    val background: Color,
    val surface: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val credit: Color,
    val warning: Color,
    val danger: Color,
    val isDark: Boolean,
)

internal val LightColors = HisaabColors(
    background = Color(0xFFFAFAF7),
    surface = Color(0xFFFFFFFF),
    outline = Color(0xFFE7E6E1),
    textPrimary = Color(0xFF111111),
    textSecondary = Color(0xFF6B6B6B),
    accent = Color(0xFF4F46E5),
    onAccent = Color(0xFFFFFFFF),
    credit = Color(0xFF15803D),
    warning = Color(0xFFB45309),
    danger = Color(0xFFB91C1C),
    isDark = false,
)

internal val DarkColors = HisaabColors(
    background = Color(0xFF0E0E10),
    surface = Color(0xFF17171A),
    outline = Color(0xFF2A2A2E),
    textPrimary = Color(0xFFF2F2F2),
    textSecondary = Color(0xFF9A9AA0),
    accent = Color(0xFF8B8CF8),
    onAccent = Color(0xFF0E0E10),
    credit = Color(0xFF4ADE80),
    warning = Color(0xFFFBBF24),
    danger = Color(0xFFF87171),
    isDark = true,
)
