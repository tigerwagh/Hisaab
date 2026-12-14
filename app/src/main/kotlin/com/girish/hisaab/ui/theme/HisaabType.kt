package com.girish.hisaab.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.girish.hisaab.R

@OptIn(ExperimentalTextApi::class)
private fun inter(weight: FontWeight) = Font(
    resId = R.font.inter,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val Inter = FontFamily(inter(FontWeight.Normal), inter(FontWeight.Medium), inter(FontWeight.SemiBold))

/** Digits of equal width, so amounts line up in lists. */
private const val TABULAR = "tnum"

/** SPEC §8.2. */
@Immutable
data class HisaabType(
    val hero: TextStyle = style(44, 52, FontWeight.SemiBold),
    val title: TextStyle = style(20, 28, FontWeight.Medium),
    val body: TextStyle = style(16, 24, FontWeight.Normal),
    val bodyStrong: TextStyle = style(16, 24, FontWeight.Medium),
    val label: TextStyle = style(13, 18, FontWeight.Medium),
    val caption: TextStyle = style(12, 16, FontWeight.Normal),
)

private fun style(size: Int, lineHeight: Int, weight: FontWeight) = TextStyle(
    fontFamily = Inter,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontFeatureSettings = TABULAR,
)
