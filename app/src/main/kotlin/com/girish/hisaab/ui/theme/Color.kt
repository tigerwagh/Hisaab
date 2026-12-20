package com.girish.hisaab.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.girish.hisaab.domain.model.Category

/**
 * SPEC §8.2. Colour only ever means a state: amber 80%, red over limit, green money in, accent the next action.
 * The one exception is [categories]: a fixed colour per category, so charts and their labels match (SPEC FR-I3).
 */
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
    /** One per [Category], in its order. */
    val categories: List<Color>,
    val uncategorised: Color,
    val isDark: Boolean,
) {
    fun of(category: Category?): Color = if (category == null) uncategorised else categories[category.ordinal]
}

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
    categories = listOf(
        Color(0xFFEA7A3B), // food
        Color(0xFF8B5CF6), // drinks
        Color(0xFF0EA5E9), // travel
        Color(0xFF16A34A), // groceries
        Color(0xFFDB2777), // shopping
        Color(0xFF0F766E), // rent
        Color(0xFFCA8A04), // entertainment
        Color(0xFF64748B), // others
    ),
    uncategorised = Color(0xFFD4D4D8),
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
    categories = listOf(
        Color(0xFFFB923C),
        Color(0xFFA78BFA),
        Color(0xFF38BDF8),
        Color(0xFF34D399),
        Color(0xFFF472B6),
        Color(0xFF2DD4BF),
        Color(0xFFFACC15),
        Color(0xFF94A3B8),
    ),
    uncategorised = Color(0xFF52525B),
    isDark = true,
)
